package com.example.ui.components

import android.content.Context
import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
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
import kotlinx.coroutines.launch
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
            surface = Color(0xF508080A),
            surfaceElevated = Color(0xE614141A),
            pillGlassFill = Color(0xFA000000),
            border = Color(0xFF2B2B36),
            borderHighlight = Color(0xFF454556)
        )
        return DynamicIslandVisualSpec(
            theme = DynamicIslandTheme.DOT,
            palette = dotPalette,
            smallPillFill = Color(0xFF000000),
            smallPillGlowBrush = Brush.horizontalGradient(
                colors = listOf(
                    Color(0x28D71921),
                    Color(0x00000000),
                    Color(0x1CD71921)
                )
            ),
            smallPillBorder = Brush.verticalGradient(
                colors = listOf(
                    Color(0x4CFFFFFF),
                    Color(0x1EFFFFFF),
                    Color(0x3CD71921)
                )
            ),
            largeCardFill = Color(0xF408080B),
            largeCardSubFill = Color(0xD814141B),
            largeCardBorder = Brush.verticalGradient(
                colors = listOf(
                    Color(0x46FFFFFF),
                    Color(0x18FFFFFF),
                    Color(0x3AD71921)
                )
            ),
            scrimColor = Color.Black.copy(alpha = 0.50f),
            dotLedColor = Color(0xFFFF3B45)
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
    val surface = (dynColors?.surfaceContainerHigh ?: dynColors?.surface ?: Color(0xFF121620)).copy(alpha = 0.95f)
    val surfaceElevated = (dynColors?.surfaceContainerHighest ?: dynColors?.surfaceVariant ?: Color(0xFF1C2230)).copy(alpha = 0.92f)
    val textPrimary = dynColors?.onSurface ?: Color(0xFFF4F6FC)
    val textSecondary = dynColors?.onSurfaceVariant ?: Color(0xFFB5BECE)
    val outline = dynColors?.outlineVariant ?: Color(0xFF3E4659)

    val matPalette = FocusThemePalette(
        theme = AppVisualTheme.LIQUID_GLASS,
        background = Color(0xFF0B0E14),
        surface = surface,
        surfaceElevated = surfaceElevated,
        pillGlassFill = surface.copy(alpha = 0.96f),
        border = outline.copy(alpha = 0.48f),
        borderHighlight = primary.copy(alpha = 0.34f),
        primary = primary,
        primarySecondary = secondary,
        primaryDeep = primaryContainer,
        primaryGlow = primaryContainer.copy(alpha = 0.45f),
        primaryContainer = primaryContainer.copy(alpha = 0.70f),
        primaryBorderTint = primary.copy(alpha = 0.38f),
        onPrimary = onPrimary,
        textPrimary = textPrimary,
        textSecondary = textSecondary,
        success = tertiary,
        warning = Color(0xFFFFC857),
        error = Color(0xFFFF6E75),
        displayFont = PlusJakartaSans,
        numeralFont = JetBrainsMono,
        bodyFont = PlusJakartaSans,
        isLiquidGlass = false
    )

    return DynamicIslandVisualSpec(
        theme = DynamicIslandTheme.MATERIAL_YOU,
        palette = matPalette,
        smallPillFill = (dynColors?.surfaceContainerLowest ?: Color(0xFF0A0D14)).copy(alpha = 0.98f),
        smallPillGlowBrush = Brush.horizontalGradient(
            colors = listOf(
                primaryContainer.copy(alpha = 0.38f),
                Color.Transparent,
                tertiary.copy(alpha = 0.22f)
            )
        ),
        smallPillBorder = Brush.verticalGradient(
            colors = listOf(
                primary.copy(alpha = 0.44f),
                outline.copy(alpha = 0.34f),
                primaryContainer.copy(alpha = 0.46f)
            )
        ),
        largeCardFill = surface,
        largeCardSubFill = surfaceElevated,
        largeCardBorder = Brush.verticalGradient(
            colors = listOf(
                primary.copy(alpha = 0.44f),
                outline.copy(alpha = 0.28f),
                primaryContainer.copy(alpha = 0.46f)
            )
        ),
        scrimColor = Color.Black.copy(alpha = 0.44f),
        dotLedColor = primary
    )
}

/**
 * Shared sizing geometry between [com.example.service.DynamicIslandService] and
 * [SmallDynamicIslandPill] so WindowManager alignment and visual pill stay pixel-locked.
 *
 * Width scale 0.50..1.00 -> 122dp..192dp (default 0.75 = 157dp)
 * Height dp 28..46dp -> default 34dp (wraps standard punch-hole cameras with clean proportions)
 */
object DynamicIslandDimensions {
    const val MIN_SCALE = FocusSettingsRepository.MIN_DI_SCALE
    const val MAX_SCALE = FocusSettingsRepository.MAX_DI_SCALE
    const val MIN_WIDTH_DP = 122f
    const val MAX_WIDTH_DP = 192f
    const val MIN_HEIGHT_DP = FocusSettingsRepository.MIN_DI_HEIGHT_DP.toFloat()
    const val MAX_HEIGHT_DP = FocusSettingsRepository.MAX_DI_HEIGHT_DP.toFloat()
    const val DEFAULT_HEIGHT_DP = FocusSettingsRepository.DEFAULT_DI_HEIGHT_DP.toFloat()
    const val SMALL_TOUCH_APRON_H_DP = 6f
    const val SMALL_TOUCH_APRON_BOTTOM_DP = 12f

    fun normalizedProgress(scale: Float): Float {
        val clamped = scale.coerceIn(MIN_SCALE, MAX_SCALE)
        return ((clamped - MIN_SCALE) / (MAX_SCALE - MIN_SCALE)).coerceIn(0f, 1f)
    }

    fun normalizedHeightProgress(heightDp: Int): Float {
        val clamped = pillHeightDp(heightDp)
        return ((clamped - MIN_HEIGHT_DP) / (MAX_HEIGHT_DP - MIN_HEIGHT_DP)).coerceIn(0f, 1f)
    }

    fun pillWidthDp(scale: Float, screenWidthDp: Float): Float {
        val t = normalizedProgress(scale)
        val raw = MIN_WIDTH_DP + (MAX_WIDTH_DP - MIN_WIDTH_DP) * t
        return raw.coerceAtMost((screenWidthDp - 16f).coerceAtLeast(MIN_WIDTH_DP))
    }

    fun pillHeightDp(heightDp: Int): Float {
        return heightDp.toFloat().coerceIn(MIN_HEIGHT_DP, MAX_HEIGHT_DP)
    }

    /**
     * Compact iOS-style Split Satellite Bubble width (same height as the main island, sitting
     * beside another app's island on the exact same status-bar row with zero vertical space loss).
     */
    fun splitBubbleWidthDp(kind: ActiveIslandKind, heightDp: Int): Float {
        val h = pillHeightDp(heightDp)
        return when (kind) {
            ActiveIslandKind.ESSENTIAL_APP -> h // Perfect circular iOS lock satellite orb
            ActiveIslandKind.NOTIFICATION_SUMMARY -> (h + 22f).coerceIn(54f, 68f)
            ActiveIslandKind.SCHEDULE_WARNING -> (h + 34f).coerceIn(66f, 80f)
            ActiveIslandKind.CELEBRATION -> (h + 26f).coerceIn(58f, 72f)
            ActiveIslandKind.SETTINGS_PREVIEW -> (h + 28f).coerceIn(60f, 74f)
            ActiveIslandKind.ALIGNMENT_GUIDE -> (h + 24f).coerceIn(56f, 70f)
            ActiveIslandKind.NONE -> h
        }
    }
}

@Composable
fun DynamicIslandOverlayRoot(
    uiState: DynamicIslandUiState,
    settings: FocusSettingsState,
    blockerState: NotificationBlockerState,
    expandedTopAnchorDp: Float = 52f,
    isSplitBubble: Boolean = false,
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
    val heightDp = settings.dynamicIslandHeightDp.coerceIn(
        FocusSettingsRepository.MIN_DI_HEIGHT_DP,
        FocusSettingsRepository.MAX_DI_HEIGHT_DP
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
                expandedTopAnchorDp = expandedTopAnchorDp,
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
                heightDp = heightDp,
                isSplitBubble = isSplitBubble,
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
 * Sleek Dynamic Island capsule aligned to the front camera punch hole.
 * Uses a symmetric 3-zone wing layout (Left Wing | Camera Cutout Gap | Right Wing) with sharp,
 * legible iconography and high-contrast tabular typography scaled cleanly to height & width.
 */
@Composable
fun SmallDynamicIslandPill(
    uiState: DynamicIslandUiState,
    spec: DynamicIslandVisualSpec,
    blockerState: NotificationBlockerState,
    nowMs: Long,
    scale: Float,
    heightDp: Int = FocusSettingsRepository.DEFAULT_DI_HEIGHT_DP,
    isSplitBubble: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = rememberFocusHaptics()
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.93f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
        label = "small_island_press"
    )

    val inf = rememberInfiniteTransition(label = "island_led")
    val ledPulse by inf.animateFloat(
        initialValue = 0.45f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1350, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "led_pulse"
    )

    val screenWidthDp = LocalConfiguration.current.screenWidthDp.coerceAtLeast(300).toFloat()
    val wProgress = DynamicIslandDimensions.normalizedProgress(scale)
    val hProgress = DynamicIslandDimensions.normalizedHeightProgress(heightDp)
    val pillWidthDp = if (isSplitBubble) {
        DynamicIslandDimensions.splitBubbleWidthDp(uiState.activeKind, heightDp)
    } else {
        DynamicIslandDimensions.pillWidthDp(scale, screenWidthDp)
    }
    val pillHeightDp = DynamicIslandDimensions.pillHeightDp(heightDp)
    val pillShape = RoundedCornerShape(50)
    val hPad = if (isSplitBubble) {
        if (uiState.activeKind == ActiveIslandKind.ESSENTIAL_APP) 0.dp else 7.dp
    } else {
        (8f + 4.5f * wProgress).dp
    }

    if (uiState.activeKind == ActiveIslandKind.ALIGNMENT_GUIDE) {
        // Precision Camera-Aim Alignment Guide:
        // Pure crisp white pill + bold black outline + crimson viewfinder bullseye + corner
        // focus brackets + X/Y center crosshairs so centering on any camera cutout is effortless.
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
                val aimRed = Color(0xFFD71921)
                val axisGray = Color(0x66000000)
                val bracketBlack = Color(0xEE000000)

                val ringRadius = (size.height * 0.29f).coerceIn(6.dp.toPx(), 11.5.dp.toPx())
                val boxHalf = ringRadius + 3.5.dp.toPx()
                val bracketLen = (boxHalf * 0.45f).coerceIn(3.5.dp.toPx(), 6.5.dp.toPx())

                // Subtle horizontal alignment axis across both wings (stops cleanly before viewfinder)
                val edgePad = 10.dp.toPx()
                val axisStroke = 1.dp.toPx()
                if (cx - boxHalf - 4.dp.toPx() > edgePad) {
                    drawLine(
                        color = axisGray,
                        start = Offset(edgePad, cy),
                        end = Offset(cx - boxHalf - 3.dp.toPx(), cy),
                        strokeWidth = axisStroke,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = axisGray,
                        start = Offset(cx + boxHalf + 3.dp.toPx(), cy),
                        end = Offset(size.width - edgePad, cy),
                        strokeWidth = axisStroke,
                        cap = StrokeCap.Round
                    )
                }

                // Top & bottom 12-o'clock / 6-o'clock center border ticks
                val vTickLen = (size.height * 0.14f).coerceIn(3.dp.toPx(), 5.5.dp.toPx())
                drawLine(
                    color = aimRed,
                    start = Offset(cx, 1.5.dp.toPx()),
                    end = Offset(cx, 1.5.dp.toPx() + vTickLen),
                    strokeWidth = 1.6.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = aimRed,
                    start = Offset(cx, size.height - 1.5.dp.toPx()),
                    end = Offset(cx, size.height - 1.5.dp.toPx() - vTickLen),
                    strokeWidth = 1.6.dp.toPx(),
                    cap = StrokeCap.Round
                )

                // 4 Camera viewfinder focus corner brackets around the punch-hole center
                val bStroke = 1.6.dp.toPx()
                val left = cx - boxHalf
                val right = cx + boxHalf
                val top = (cy - boxHalf).coerceAtLeast(3.dp.toPx())
                val bottom = (cy + boxHalf).coerceAtMost(size.height - 3.dp.toPx())

                // Top-left ⌜
                drawLine(bracketBlack, Offset(left, top), Offset(left + bracketLen, top), bStroke, StrokeCap.Round)
                drawLine(bracketBlack, Offset(left, top), Offset(left, top + bracketLen), bStroke, StrokeCap.Round)
                // Top-right ⌝
                drawLine(bracketBlack, Offset(right, top), Offset(right - bracketLen, top), bStroke, StrokeCap.Round)
                drawLine(bracketBlack, Offset(right, top), Offset(right, top + bracketLen), bStroke, StrokeCap.Round)
                // Bottom-left ⌞
                drawLine(bracketBlack, Offset(left, bottom), Offset(left + bracketLen, bottom), bStroke, StrokeCap.Round)
                drawLine(bracketBlack, Offset(left, bottom), Offset(left, bottom - bracketLen), bStroke, StrokeCap.Round)
                // Bottom-right ⌟
                drawLine(bracketBlack, Offset(right, bottom), Offset(right - bracketLen, bottom), bStroke, StrokeCap.Round)
                drawLine(bracketBlack, Offset(right, bottom), Offset(right, bottom - bracketLen), bStroke, StrokeCap.Round)

                // High-contrast crimson camera lens target ring + center dot
                drawCircle(
                    color = aimRed,
                    radius = ringRadius,
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.7.dp.toPx())
                )
                drawCircle(
                    color = aimRed,
                    radius = 2.dp.toPx(),
                    center = Offset(cx, cy)
                )
            }
        }
        return
    }

    // Transparent touch apron expands the vertical tap target while keeping the visible capsule
    // sleek and anchored to exact y = windowY.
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
                        val step = (5.8f + 1.2f * wProgress).dp.toPx()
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
                targetState = uiState.activeKind to isSplitBubble,
                transitionSpec = {
                    (fadeIn(tween(200)) + scaleIn(initialScale = 0.88f, animationSpec = tween(220)))
                        .togetherWith(fadeOut(tween(150)) + scaleOut(targetScale = 0.92f, animationSpec = tween(150)))
                },
                label = "small_island_mode"
            ) { (kind, splitMode) ->
                if (splitMode) {
                    SplitSatelliteBubbleContent(
                        kind = kind,
                        uiState = uiState,
                        blockerState = blockerState,
                        spec = spec,
                        nowMs = nowMs,
                        heightProgress = hProgress,
                        pillHeightDp = pillHeightDp,
                        ledPulse = ledPulse
                    )
                } else {
                    when (kind) {
                        ActiveIslandKind.ESSENTIAL_APP -> {
                            val info = uiState.essentialApp
                            if (info != null) {
                                SmallEssentialAppContent(
                                    info = info,
                                    spec = spec,
                                    nowMs = nowMs,
                                    widthProgress = wProgress,
                                    heightProgress = hProgress,
                                    pillWidthDp = pillWidthDp,
                                    pillHeightDp = pillHeightDp,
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
                                    widthProgress = wProgress,
                                    heightProgress = hProgress,
                                    pillHeightDp = pillHeightDp,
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
                                    widthProgress = wProgress,
                                    heightProgress = hProgress,
                                    pillWidthDp = pillWidthDp,
                                    pillHeightDp = pillHeightDp,
                                    ledPulse = ledPulse
                                )
                            }
                        }
                        ActiveIslandKind.NOTIFICATION_SUMMARY -> {
                            SmallNotificationSummaryContent(
                                blockerState = blockerState,
                                spec = spec,
                                widthProgress = wProgress,
                                heightProgress = hProgress,
                                pillWidthDp = pillWidthDp,
                                pillHeightDp = pillHeightDp,
                                ledPulse = ledPulse
                            )
                        }
                        ActiveIslandKind.SETTINGS_PREVIEW -> {
                            SmallSettingsPreviewContent(
                                spec = spec,
                                widthProgress = wProgress,
                                heightProgress = hProgress,
                                pillHeightDp = pillHeightDp,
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
}

/**
 * Sleek iOS Twin-Island Satellite Bubble rendered on the EXACT same horizontal status-bar row
 * beside another app's active Dynamic Island (Hotspot, Music, Calls, Timers) so both islands
 * coexist with zero vertical screen waste and full tap interactivity.
 */
@Composable
private fun SplitSatelliteBubbleContent(
    kind: ActiveIslandKind,
    uiState: DynamicIslandUiState,
    blockerState: NotificationBlockerState,
    spec: DynamicIslandVisualSpec,
    nowMs: Long,
    heightProgress: Float,
    pillHeightDp: Float,
    ledPulse: Float
) {
    val palette = spec.palette
    val iconDp = (pillHeightDp * 0.44f).coerceIn(13f, 18f).dp
    val textSp = (11f + 1.2f * heightProgress).coerceIn(11f, 13.2f).sp

    when (kind) {
        ActiveIslandKind.ESSENTIAL_APP -> {
            // Pure circular iOS satellite orb with pulsing lock icon — tap returns straight to Focus Lock
            val tint = if (spec.theme == DynamicIslandTheme.DOT) Color(0xFFFF4D57) else palette.primary
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size((pillHeightDp * 0.72f).dp)
                        .clip(CircleShape)
                        .background(tint.copy(alpha = 0.16f + 0.12f * ledPulse)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = "Return to Focus Lock",
                        tint = tint,
                        modifier = Modifier.size(iconDp)
                    )
                }
            }
        }
        ActiveIslandKind.SCHEDULE_WARNING -> {
            val warning = uiState.scheduleWarning ?: return
            val remainingMs = (warning.startTimeMs - nowMs).coerceAtLeast(0L)
            val countdown = formatCompactCountdown(remainingMs)
            val amber = Color(0xFFFFBF47)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Schedule,
                    contentDescription = "Upcoming Schedule",
                    tint = amber,
                    modifier = Modifier.size((pillHeightDp * 0.38f).coerceIn(11.5f, 15.5f).dp)
                )
                Text(
                    text = countdown,
                    fontFamily = palette.numeralFont,
                    fontSize = textSp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.3).sp,
                    color = amber,
                    maxLines = 1,
                    softWrap = false,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
            }
        }
        ActiveIslandKind.NOTIFICATION_SUMMARY -> {
            val count = blockerState.lastSessionSummary.size.coerceAtLeast(1)
            val accent = if (spec.theme == DynamicIslandTheme.DOT) Color(0xFFFF4D57) else palette.primary
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.NotificationsOff,
                    contentDescription = "Blocked notifications summary",
                    tint = accent,
                    modifier = Modifier.size((pillHeightDp * 0.40f).coerceIn(12f, 16f).dp)
                )
                Text(
                    text = count.toString(),
                    fontFamily = palette.numeralFont,
                    fontSize = textSp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    softWrap = false,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
            }
        }
        ActiveIslandKind.CELEBRATION -> {
            val cel = uiState.activeCelebration ?: return
            val accent = celebrationAccentColor(cel.type, palette)
            val icon = celebrationIcon(cel.type)
            val shortTag = when (cel.type) {
                DynamicIslandCelebrationType.STREAK -> "${cel.streakDays}D"
                DynamicIslandCelebrationType.DAILY_GOAL -> "${cel.goalPercent}%"
                DynamicIslandCelebrationType.RANK_UP -> "UP"
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = cel.title,
                    tint = accent,
                    modifier = Modifier.size((pillHeightDp * 0.40f).coerceIn(12f, 16f).dp)
                )
                Text(
                    text = shortTag,
                    fontFamily = JetBrainsMono,
                    fontSize = textSp,
                    fontWeight = FontWeight.Bold,
                    color = accent,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
        ActiveIslandKind.SETTINGS_PREVIEW -> {
            val accent = if (spec.theme == DynamicIslandTheme.DOT) Color(0xFFFF4D57) else palette.primary
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = "Live preview",
                    tint = accent,
                    modifier = Modifier.size((pillHeightDp * 0.38f).coerceIn(11.5f, 15.5f).dp)
                )
                Text(
                    text = "04:59",
                    fontFamily = palette.numeralFont,
                    fontSize = textSp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.3).sp,
                    color = Color.White,
                    maxLines = 1,
                    softWrap = false,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
            }
        }
        ActiveIslandKind.ALIGNMENT_GUIDE,
        ActiveIslandKind.NONE -> Unit
    }
}

/**
 * Symmetric 3-zone layout keeping a clean center gap for the front camera punch hole so neither
 * wing can ever collide with the camera cutout at any width (122dp..192dp).
 */
@Composable
private fun CompactCameraWingRow(
    widthProgress: Float,
    leftContent: @Composable () -> Unit,
    rightContent: @Composable () -> Unit
) {
    val cameraGapDp = (22f + 6f * widthProgress).dp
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
private fun SmallIslandIconBadge(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String?,
    tint: Color,
    pillHeightDp: Float
) {
    val badgeDp = (pillHeightDp * 0.62f).coerceIn(19f, 28f).dp
    val iconDp = (pillHeightDp * 0.37f).coerceIn(11.5f, 17f).dp
    Box(
        modifier = Modifier
            .size(badgeDp)
            .clip(CircleShape)
            .background(tint.copy(alpha = 0.22f))
            .border(0.75.dp, tint.copy(alpha = 0.42f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(iconDp)
        )
    }
}

@Composable
private fun SmallEssentialAppContent(
    info: DynamicIslandEssentialApp,
    spec: DynamicIslandVisualSpec,
    nowMs: Long,
    widthProgress: Float,
    heightProgress: Float,
    pillWidthDp: Float,
    pillHeightDp: Float,
    ledPulse: Float
) {
    val palette = spec.palette
    val timerText = if (info.isScheduled && info.scheduledEndMs != null && info.scheduledEndMs > 0L) {
        formatCompactCountdown(info.scheduledEndMs - nowMs)
    } else {
        formatCompactElapsed(nowMs - info.sessionStartMs)
    }
    val textSp = (11f + 1.4f * widthProgress + 1.1f * heightProgress).coerceIn(11f, 13.8f).sp
    val iconTint = if (spec.theme == DynamicIslandTheme.DOT) Color(0xFFFF4D57) else palette.primary

    CompactCameraWingRow(
        widthProgress = widthProgress,
        leftContent = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                SmallIslandIconBadge(
                    icon = Icons.Filled.Lock,
                    contentDescription = "Return to Focus Lock",
                    tint = iconTint,
                    pillHeightDp = pillHeightDp
                )
                if (pillWidthDp >= 174f) {
                    Text(
                        text = info.appLabel,
                        fontFamily = palette.displayFont,
                        fontSize = (10.5f + 0.8f * heightProgress).sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White.copy(alpha = 0.92f),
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
                letterSpacing = (-0.25).sp,
                color = Color.White,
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
    widthProgress: Float,
    heightProgress: Float,
    pillHeightDp: Float,
    ledPulse: Float
) {
    val palette = spec.palette
    val remainingMs = (warning.startTimeMs - nowMs).coerceAtLeast(0L)
    val countdownText = formatCompactCountdown(remainingMs)
    val textSp = (11.2f + 1.4f * widthProgress + 1.1f * heightProgress).coerceIn(11.2f, 14f).sp
    val amberGlow = Color(0xFFFFBF47)

    // Clean timer-only countdown pill: glowing amber clock + pulse on left, crisp countdown timer on right.
    CompactCameraWingRow(
        widthProgress = widthProgress,
        leftContent = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                SmallIslandIconBadge(
                    icon = Icons.Outlined.Schedule,
                    contentDescription = "Upcoming Schedule",
                    tint = amberGlow,
                    pillHeightDp = pillHeightDp
                )
            }
        },
        rightContent = {
            Text(
                text = countdownText,
                fontFamily = palette.numeralFont,
                fontSize = textSp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.25).sp,
                color = amberGlow,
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
    widthProgress: Float,
    heightProgress: Float,
    pillWidthDp: Float,
    pillHeightDp: Float,
    ledPulse: Float
) {
    val palette = spec.palette
    val accent = celebrationAccentColor(celebration.type, palette)
    val icon = celebrationIcon(celebration.type)
    val textSp = (10.5f + 1.2f * widthProgress + 1f * heightProgress).coerceIn(10.5f, 13f).sp
    val compactLabel = if (pillWidthDp < 164f) {
        when (celebration.type) {
            DynamicIslandCelebrationType.STREAK -> "${celebration.streakDays}D"
            DynamicIslandCelebrationType.DAILY_GOAL -> "${celebration.goalPercent}%"
            DynamicIslandCelebrationType.RANK_UP -> "RANK+"
        }
    } else {
        celebration.badgeText.ifBlank { celebration.title }
    }

    CompactCameraWingRow(
        widthProgress = widthProgress,
        leftContent = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                SmallIslandIconBadge(
                    icon = icon,
                    contentDescription = celebration.title,
                    tint = accent,
                    pillHeightDp = pillHeightDp
                )
            }
        },
        rightContent = {
            Text(
                text = compactLabel,
                fontFamily = JetBrainsMono,
                fontSize = textSp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.15).sp,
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
    widthProgress: Float,
    heightProgress: Float,
    pillWidthDp: Float,
    pillHeightDp: Float,
    ledPulse: Float
) {
    val palette = spec.palette
    val count = blockerState.totalBlockedCount
    val iconTint = if (spec.theme == DynamicIslandTheme.DOT) Color(0xFFFF4D57) else palette.primary
    val textSp = (11f + 1.2f * widthProgress + 1.1f * heightProgress).coerceIn(11f, 13.5f).sp
    val countLabel = if (pillWidthDp >= 166f) "$count NEW" else "$count"

    CompactCameraWingRow(
        widthProgress = widthProgress,
        leftContent = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                SmallIslandIconBadge(
                    icon = Icons.Outlined.NotificationsOff,
                    contentDescription = "Blocked notifications",
                    tint = iconTint,
                    pillHeightDp = pillHeightDp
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
                    fontSize = textSp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    softWrap = false,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
                Icon(
                    imageVector = Icons.Outlined.KeyboardArrowDown,
                    contentDescription = "Expand summary",
                    tint = iconTint,
                    modifier = Modifier.size((13f + 2f * heightProgress).dp)
                )
            }
        }
    )
}

@Composable
private fun SmallSettingsPreviewContent(
    spec: DynamicIslandVisualSpec,
    widthProgress: Float,
    heightProgress: Float,
    pillHeightDp: Float,
    ledPulse: Float
) {
    val palette = spec.palette
    val iconTint = if (spec.theme == DynamicIslandTheme.DOT) Color(0xFFFF4D57) else palette.primary
    val textSp = (11f + 1.4f * widthProgress + 1.1f * heightProgress).coerceIn(11f, 13.8f).sp

    CompactCameraWingRow(
        widthProgress = widthProgress,
        leftContent = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                SmallIslandIconBadge(
                    icon = Icons.Filled.Lock,
                    contentDescription = "Live preview",
                    tint = iconTint,
                    pillHeightDp = pillHeightDp
                )
            }
        },
        rightContent = {
            Text(
                text = "05:00",
                fontFamily = palette.numeralFont,
                fontSize = textSp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.25).sp,
                color = Color.White,
                maxLines = 1,
                softWrap = false,
                style = TextStyle(fontFeatureSettings = "tnum")
            )
        }
    )
}

/**
 * Industrial-grade detached expanded Dynamic Island card anchored cleanly underneath the small
 * island / camera cutout with generous left & right breathing room (22dp+) and deeply curved
 * 36dp corners. Springs organically downward from the cutout on open and smoothly collapses
 * back upward into the cutout on close/dismiss.
 */
@Composable
private fun ExpandedLargeIslandOverlay(
    uiState: DynamicIslandUiState,
    spec: DynamicIslandVisualSpec,
    blockerState: NotificationBlockerState,
    nowMs: Long,
    expandedTopAnchorDp: Float,
    onIslandClick: () -> Unit,
    onOutsideClick: () -> Unit,
    onStartScheduleNow: () -> Unit,
    onDismissNotificationSummary: () -> Unit,
    onDismissCelebration: () -> Unit
) {
    val palette = spec.palette
    val haptics = rememberFocusHaptics()
    val scope = rememberCoroutineScope()
    val outsideInteraction = remember { MutableInteractionSource() }
    val cardInteraction = remember { MutableInteractionSource() }
    val cardShape = remember { RoundedCornerShape(36.dp) }
    val topMargin = expandedTopAnchorDp.coerceIn(36f, 150f).dp

    val expandProgress = remember { Animatable(0f) }
    val scrimProgress = remember { Animatable(0f) }
    var isClosing by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        launch {
            scrimProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
            )
        }
        expandProgress.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = 0.74f,
                stiffness = 380f
            )
        )
    }

    fun animateCloseAndRun(onFinished: () -> Unit) {
        if (isClosing) return
        isClosing = true
        scope.launch {
            launch {
                scrimProgress.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing)
                )
            }
            expandProgress.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 185, easing = FastOutSlowInEasing)
            )
            onFinished()
        }
    }

    val p = expandProgress.value.coerceIn(0f, 1.08f)
    val s = scrimProgress.value.coerceIn(0f, 1f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(spec.scrimColor.copy(alpha = spec.scrimColor.alpha * s))
            .clickable(
                interactionSource = outsideInteraction,
                indication = null
            ) {
                haptics.tick()
                animateCloseAndRun(onOutsideClick)
            }
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .widthIn(max = 384.dp)
                .padding(top = topMargin, start = 22.dp, end = 22.dp)
                .graphicsLayer {
                    transformOrigin = TransformOrigin(0.5f, 0f)
                    scaleX = 0.54f + 0.46f * p
                    scaleY = 0.36f + 0.64f * p
                    translationY = (-24f * (1f - p.coerceAtMost(1f))) * density
                    alpha = (p * 1.85f).coerceIn(0f, 1f)
                }
                .shadow(
                    elevation = 22.dp,
                    shape = cardShape,
                    ambientColor = Color.Black.copy(alpha = 0.7f),
                    spotColor = Color.Black.copy(alpha = 0.8f)
                )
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
                                    color = Color.White.copy(alpha = 0.032f),
                                    radius = 0.8.dp.toPx(),
                                    center = Offset(x, y)
                                )
                                y += step
                            }
                            x += step
                        }
                        drawRect(
                            brush = Brush.verticalGradient(
                                0f to Color.White.copy(alpha = 0.055f),
                                0.24f to Color.Transparent
                            )
                        )
                    } else {
                        drawRect(
                            brush = Brush.verticalGradient(
                                0f to palette.primary.copy(alpha = 0.14f),
                                0.34f to Color.Transparent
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
                .padding(horizontal = 18.dp, vertical = 18.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                when (uiState.activeKind) {
                    ActiveIslandKind.SCHEDULE_WARNING -> {
                        val warning = uiState.scheduleWarning
                        if (warning != null) {
                            LargeScheduleWarningCardContent(
                                warning = warning,
                                spec = spec,
                                nowMs = nowMs,
                                onCollapse = { animateCloseAndRun(onIslandClick) },
                                onStartNow = { animateCloseAndRun(onStartScheduleNow) }
                            )
                        }
                    }
                    ActiveIslandKind.NOTIFICATION_SUMMARY -> {
                        LargeNotificationSummaryCardContent(
                            blockerState = blockerState,
                            spec = spec,
                            onCollapse = { animateCloseAndRun(onIslandClick) },
                            onOkDismiss = { animateCloseAndRun(onDismissNotificationSummary) }
                        )
                    }
                    ActiveIslandKind.CELEBRATION -> {
                        val cel = uiState.activeCelebration
                        if (cel != null) {
                            LargeCelebrationCardContent(
                                celebration = cel,
                                spec = spec,
                                onDismiss = { animateCloseAndRun(onDismissCelebration) }
                            )
                        }
                    }
                    ActiveIslandKind.SETTINGS_PREVIEW -> {
                        LargeSettingsPreviewCardContent(
                            spec = spec,
                            onCollapse = { animateCloseAndRun(onIslandClick) }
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
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(palette.warning.copy(alpha = 0.16f))
                    .border(0.8.dp, palette.warning.copy(alpha = 0.35f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Schedule,
                    contentDescription = null,
                    tint = palette.warning,
                    modifier = Modifier.size(19.dp)
                )
            }
            Column {
                Text(
                    text = if (spec.theme == DynamicIslandTheme.DOT) "SCHEDULE COUNTDOWN" else "Upcoming Focus Block",
                    fontFamily = if (spec.theme == DynamicIslandTheme.DOT) JetBrainsMono else palette.bodyFont,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = if (spec.theme == DynamicIslandTheme.DOT) 0.9.sp else 0.sp,
                    color = palette.warning
                )
                Text(
                    text = warning.scheduleName,
                    fontFamily = palette.displayFont,
                    fontSize = 18.sp,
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
            color = spec.largeCardSubFill,
            border = BorderStroke(0.75.dp, palette.border.copy(alpha = 0.65f))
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
        shape = RoundedCornerShape(24.dp),
        color = spec.largeCardSubFill,
        border = BorderStroke(0.85.dp, palette.border.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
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
                        fontSize = 11.5.sp,
                        color = palette.textSecondary
                    )
                    Text(
                        text = formatShortCountdown(remainingMs),
                        fontFamily = palette.numeralFont,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary,
                        style = TextStyle(fontFeatureSettings = "tnum")
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Window",
                        fontFamily = palette.bodyFont,
                        fontSize = 11.sp,
                        color = palette.textSecondary
                    )
                    Text(
                        text = "${timeFmt.format(Date(warning.startTimeMs))} → ${timeFmt.format(Date(warning.endTimeMs))}",
                        fontFamily = JetBrainsMono,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.textPrimary
                    )
                }
            }

            if (spec.theme == DynamicIslandTheme.DOT) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                ) {
                    val dotCount = 26
                    val radius = 2.dp.toPx()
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
            .height(46.dp)
    ) {
        Icon(
            imageVector = Icons.Filled.Lock,
            contentDescription = null,
            modifier = Modifier.size(17.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = "Start Now",
            fontFamily = palette.bodyFont,
            fontSize = 14.5.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.width(6.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
            contentDescription = null,
            modifier = Modifier.size(15.dp)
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
    val listMaxHeight = (screenHeightDp * 0.42f).coerceIn(210f, 360f).dp

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        BlockedNotificationSummaryContent(
            blockerState = blockerState,
            palette = palette,
            maxListHeight = listMaxHeight,
            headerIconSize = 36.dp,
            trailingHeaderAction = {
                Surface(
                    onClick = {
                        haptics.tick()
                        onCollapse()
                    },
                    shape = CircleShape,
                    color = spec.largeCardSubFill,
                    border = BorderStroke(0.75.dp, palette.border.copy(alpha = 0.65f))
                ) {
                    Icon(
                        imageVector = Icons.Outlined.KeyboardArrowUp,
                        contentDescription = "Minimize to small island",
                        tint = palette.textSecondary,
                        modifier = Modifier.padding(7.dp).size(18.dp)
                    )
                }
            }
        )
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
            .fillMaxWidth()
            .height(46.dp)
    ) {
        Icon(
            imageVector = Icons.Outlined.Check,
            contentDescription = null,
            modifier = Modifier.size(17.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = "OK",
            fontFamily = palette.bodyFont,
            fontWeight = FontWeight.Bold,
            fontSize = 14.5.sp
        )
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
                .size(44.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.18f))
                .border(0.8.dp, accent.copy(alpha = 0.35f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(22.dp)
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = celebration.badgeText,
                fontFamily = JetBrainsMono,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
                color = accent
            )
            Text(
                text = celebration.title,
                fontFamily = palette.displayFont,
                fontSize = 18.5.sp,
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary
            )
            Text(
                text = celebration.subtitle,
                fontFamily = palette.bodyFont,
                fontSize = 12.sp,
                color = palette.textSecondary
            )
        }

        Surface(
            onClick = {
                haptics.tap()
                onDismiss()
            },
            shape = CircleShape,
            color = spec.largeCardSubFill,
            border = BorderStroke(0.75.dp, palette.border.copy(alpha = 0.65f))
        ) {
            Icon(
                imageVector = Icons.Outlined.Close,
                contentDescription = "Dismiss celebration",
                tint = palette.textSecondary,
                modifier = Modifier.padding(8.dp).size(17.dp)
            )
        }
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = spec.largeCardSubFill,
        border = BorderStroke(0.85.dp, accent.copy(alpha = 0.32f)),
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
        modifier = Modifier.fillMaxWidth().height(44.dp)
    ) {
        Text(
            text = "Keep Going",
            fontFamily = palette.bodyFont,
            fontSize = 14.sp,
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
                text = if (spec.theme == DynamicIslandTheme.DOT) "DOT EXPANDED ISLAND" else "MATERIAL YOU EXPANDED",
                fontFamily = JetBrainsMono,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
                color = palette.primary
            )
            Text(
                text = "Live Expanded Preview",
                fontFamily = palette.displayFont,
                fontSize = 18.sp,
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
            color = spec.largeCardSubFill,
            border = BorderStroke(0.75.dp, palette.border.copy(alpha = 0.65f))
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
        border = BorderStroke(0.85.dp, palette.border.copy(alpha = 0.65f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = "Schedule warnings, milestone celebrations, and your silenced notification digest smoothly expand right underneath your camera cutout like this.",
            fontFamily = palette.bodyFont,
            fontSize = 12.sp,
            lineHeight = 17.sp,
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
        Text("Collapse Preview", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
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
            color = color.copy(alpha = 0.30f * pulse),
            radius = size.minDimension * 0.5f
        )
        drawCircle(
            color = color.copy(alpha = 0.75f + 0.25f * pulse),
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
