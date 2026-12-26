package com.example.ui.components

import android.content.Context
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import android.view.View
import android.view.WindowManager
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.pow
import kotlin.math.roundToInt
import com.example.data.DynamicIslandTheme
import com.example.data.FocusSettingsRepository
import com.example.data.FocusSettingsState
import com.example.data.NotificationBlockerState
import com.example.service.ActiveIslandKind
import com.example.service.CatTouchZone
import com.example.service.DynamicIslandCelebration
import com.example.service.DynamicIslandCelebrationType
import com.example.service.DynamicIslandEssentialApp
import com.example.service.DynamicIslandScheduleWarning
import com.example.service.DynamicIslandUiState
import com.example.service.FocusCatPose
import com.example.service.FocusCatState
import com.example.service.FocusCatSwatPhase
import com.example.service.SmallPillAnchorGeometry
import com.example.ui.theme.AppVisualTheme
import com.example.ui.theme.DotGothic16
import com.example.ui.theme.FocusThemePalette
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalAnimationsEnabled
import com.example.ui.theme.LocalFocusTheme
import com.example.ui.theme.PlusJakartaSans
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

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
            surface = Color(0xFA050507),
            surfaceElevated = Color(0xEB111116),
            pillGlassFill = Color(0xFF000000),
            border = Color(0xFF282832),
            borderHighlight = Color(0xFF4A4A5B),
            primary = Color(0xFFFF3342),
            primarySecondary = Color(0xFFFF5C67),
            warning = Color(0xFFFFBE3B),
            success = Color(0xFF2EE6A0),
            displayFont = DotGothic16,
            numeralFont = DotGothic16
        )
        return DynamicIslandVisualSpec(
            theme = DynamicIslandTheme.DOT,
            palette = dotPalette,
            smallPillFill = Color(0xFF000000),
            smallPillGlowBrush = Brush.horizontalGradient(
                colors = listOf(
                    Color(0x26FF3342),
                    Color(0x00000000),
                    Color(0x18FFFFFF)
                )
            ),
            smallPillBorder = Brush.verticalGradient(
                colors = listOf(
                    Color(0x5EFFFFFF),
                    Color(0x1EFFFFFF),
                    Color(0x42FF3342)
                )
            ),
            largeCardFill = Color(0xF7040406),
            largeCardSubFill = Color(0xE6111117),
            largeCardBorder = Brush.verticalGradient(
                colors = listOf(
                    Color(0x52FFFFFF),
                    Color(0x1AFFFFFF),
                    Color(0x40FF3342)
                )
            ),
            scrimColor = Color.Black.copy(alpha = 0.48f),
            dotLedColor = Color(0xFFFF3342)
        )
    }

    val dynColors: ColorScheme? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        runCatching { dynamicDarkColorScheme(context) }.getOrNull()
    } else {
        null
    }

    val primary = dynColors?.primary ?: Color(0xFFA8C7FA)
    val onPrimary = dynColors?.onPrimary ?: Color(0xFF062E6F)
    val primaryContainer = dynColors?.primaryContainer ?: Color(0xFF283142)
    val onPrimaryContainer = dynColors?.onPrimaryContainer ?: Color(0xFFD3E3FD)
    val secondary = dynColors?.secondary ?: Color(0xFF7BE3B5)
    val tertiary = dynColors?.tertiary ?: Color(0xFFFFB2C8)
    // Neutral dark grey / charcoal surfaces (not blue!) for crisp contrast & wallpaper legibility
    val pillNeutralSurface = Color(0xFF141518)
    val surface = Color(0xF517181C)
    val surfaceElevated = Color(0xEB22242A)
    val textPrimary = dynColors?.onSurface ?: Color(0xFFF4F5F7)
    val textSecondary = dynColors?.onSurfaceVariant ?: Color(0xFFB3B7C0)
    val outline = Color(0xFF343740)

    val matPalette = FocusThemePalette(
        theme = AppVisualTheme.LIQUID_GLASS,
        background = Color(0xFF0B0C0E),
        surface = surface,
        surfaceElevated = surfaceElevated,
        pillGlassFill = pillNeutralSurface,
        border = outline.copy(alpha = 0.65f),
        borderHighlight = primary.copy(alpha = 0.44f),
        primary = primary,
        primarySecondary = secondary,
        primaryDeep = primaryContainer,
        primaryGlow = primaryContainer.copy(alpha = 0.42f),
        primaryContainer = primaryContainer,
        primaryBorderTint = primary.copy(alpha = 0.42f),
        onPrimary = onPrimary,
        textPrimary = textPrimary,
        textSecondary = textSecondary,
        success = Color(0xFF5EE8B0),
        warning = Color(0xFFFFC95C),
        error = Color(0xFFFF6E77),
        displayFont = PlusJakartaSans,
        numeralFont = PlusJakartaSans,
        bodyFont = PlusJakartaSans,
        isLiquidGlass = false
    )

    return DynamicIslandVisualSpec(
        theme = DynamicIslandTheme.MATERIAL_YOU,
        palette = matPalette,
        smallPillFill = pillNeutralSurface,
        smallPillGlowBrush = Brush.horizontalGradient(
            colors = listOf(
                primary.copy(alpha = 0.16f),
                Color.Transparent,
                tertiary.copy(alpha = 0.14f)
            )
        ),
        smallPillBorder = Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.24f),
                outline.copy(alpha = 0.65f),
                primary.copy(alpha = 0.26f)
            )
        ),
        largeCardFill = surface,
        largeCardSubFill = surfaceElevated,
        largeCardBorder = Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.20f),
                outline.copy(alpha = 0.62f),
                primary.copy(alpha = 0.26f)
            )
        ),
        scrimColor = Color.Black.copy(alpha = 0.42f),
        dotLedColor = primary
    )
}

/**
 * Shared sizing geometry between [com.example.service.DynamicIslandService] and
 * [SmallDynamicIslandPill] so WindowManager alignment and visual pill stay pixel-locked.
 */
object DynamicIslandDimensions {
    const val MIN_SCALE = FocusSettingsRepository.MIN_DI_SCALE
    const val MAX_SCALE = FocusSettingsRepository.MAX_DI_SCALE
    const val MIN_WIDTH_DP = 122f
    const val MAX_WIDTH_DP = 192f
    const val MIN_HEIGHT_DP = FocusSettingsRepository.MIN_DI_HEIGHT_DP.toFloat()
    const val MAX_HEIGHT_DP = FocusSettingsRepository.MAX_DI_HEIGHT_DP.toFloat()
    const val DEFAULT_HEIGHT_DP = FocusSettingsRepository.DEFAULT_DI_HEIGHT_DP.toFloat()
    const val SMALL_TOUCH_APRON_H_DP = 14f
    const val SMALL_TOUCH_APRON_BOTTOM_DP = 26f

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
}

@Composable
fun DynamicIslandSmallOnlyRoot(
    uiState: DynamicIslandUiState,
    settings: FocusSettingsState,
    blockerState: NotificationBlockerState,
    catState: FocusCatState = FocusCatState(),
    onIslandClick: () -> Unit,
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
    val animationsEnabled = LocalAnimationsEnabled.current

    LaunchedEffect(needsSecondTicker, animationsEnabled) {
        if (!needsSecondTicker) return@LaunchedEffect
        nowMs = System.currentTimeMillis()
        if (!animationsEnabled) return@LaunchedEffect
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(1_000L)
        }
    }

    CompositionLocalProvider(LocalFocusTheme provides spec.palette) {
        SmallDynamicIslandPill(
            uiState = uiState,
            settings = settings,
            spec = spec,
            blockerState = blockerState,
            catState = catState,
            nowMs = nowMs,
            scale = scale,
            heightDp = heightDp,
            onClick = onIslandClick
        )
    }
}

internal fun performDynamicIslandHaptic(
    view: View?,
    context: Context,
    constant: Int,
    fallbackDurationMs: Long = 16L,
    fallbackAmplitude: Int = 72
) {
    val flags = HapticFeedbackConstants.FLAG_IGNORE_VIEW_SETTING
    var performed = false
    if (view != null) {
        runCatching {
            view.isHapticFeedbackEnabled = true
            performed = view.performHapticFeedback(constant, flags)
            if (!performed && constant != HapticFeedbackConstants.CLOCK_TICK) {
                performed = view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK, flags)
            }
            if (!performed) {
                val root = view.rootView
                if (root != null && root !== view) {
                    root.isHapticFeedbackEnabled = true
                    performed = root.performHapticFeedback(constant, flags) ||
                        root.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK, flags)
                }
            }
        }
    }
    if (performed) return

    // Fallback for overlay windows where WindowManager drops performHapticFeedback (API 24-36).
    runCatching {
        val appCtx = context.applicationContext
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (appCtx.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            appCtx.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
        if (vibrator != null && vibrator.hasVibrator()) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val amp = if (vibrator.hasAmplitudeControl()) {
                    fallbackAmplitude.coerceIn(1, 255)
                } else {
                    VibrationEffect.DEFAULT_AMPLITUDE
                }
                vibrator.vibrate(VibrationEffect.createOneShot(fallbackDurationMs.coerceAtLeast(1L), amp))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(fallbackDurationMs.coerceAtLeast(1L))
            }
        }
    }
}

private fun catPettingHapticConstant(zone: CatTouchZone): Triple<Int, Long, Int> {
    return when (zone) {
        CatTouchZone.TAIL -> Triple(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                HapticFeedbackConstants.REJECT
            } else {
                HapticFeedbackConstants.LONG_PRESS
            },
            38L,
            150
        )
        CatTouchZone.BELLY, CatTouchZone.PAW -> Triple(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                HapticFeedbackConstants.SEGMENT_TICK
            } else {
                HapticFeedbackConstants.KEYBOARD_TAP
            },
            20L,
            95
        )
        CatTouchZone.HEAD, CatTouchZone.CHIN, CatTouchZone.BACK, CatTouchZone.NONE -> Triple(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                HapticFeedbackConstants.SEGMENT_FREQUENT_TICK
            } else {
                HapticFeedbackConstants.CLOCK_TICK
            },
            14L,
            62
        )
    }
}

@Composable
fun DynamicIslandExpandedOnlyRoot(
    uiState: DynamicIslandUiState,
    settings: FocusSettingsState,
    blockerState: NotificationBlockerState,
    catState: FocusCatState = FocusCatState(),
    anchorGeometry: SmallPillAnchorGeometry = SmallPillAnchorGeometry(),
    isPassThroughTopWindow: Boolean = false,
    onSwipeCollapse: () -> Unit,
    onOutsideClick: () -> Unit,
    onStartScheduleNow: () -> Unit,
    onDelayScheduleTenMin: () -> Unit = {},
    onDismissNotificationSummary: () -> Unit,
    onDismissCelebration: () -> Unit,
    onReturnToLock: () -> Unit = {},
    onPetCat: (Float) -> Unit = {},
    onFeedCat: () -> Unit = {},
    onSendButterflies: () -> Unit = {},
    onSendBubbles: () -> Unit = {},
    onTouchCat: ((CatTouchZone, Float, Boolean) -> Unit)? = null,
    onReleaseCatTouch: () -> Unit = {}
) {
    val spec = rememberDynamicIslandVisualSpec(settings.dynamicIslandTheme)
    val hostView = LocalView.current
    val context = LocalContext.current
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var lastPetHapticAtMs by remember { mutableLongStateOf(0L) }
    var lastTouchZone by remember { mutableStateOf(CatTouchZone.NONE) }

    val latestCatState by rememberUpdatedState(catState)
    val latestOnPetCat by rememberUpdatedState(onPetCat)
    val latestOnTouchCat by rememberUpdatedState(onTouchCat)
    val latestOnReleaseCatTouch by rememberUpdatedState(onReleaseCatTouch)

    val canReactToCatTouch: () -> Boolean = {
        val cur = latestCatState
        cur.pose != FocusCatPose.RUNNING_TO_FOOD &&
            cur.pose != FocusCatPose.EATING &&
            cur.swatPhase == FocusCatSwatPhase.NONE
    }

    val handlePetCat: (Float) -> Unit = { normX ->
        if (canReactToCatTouch()) {
            val now = SystemClock.elapsedRealtime()
            if (now - lastPetHapticAtMs >= 90L) {
                lastPetHapticAtMs = now
                val (constant, durMs, amp) = catPettingHapticConstant(CatTouchZone.HEAD)
                performDynamicIslandHaptic(hostView, context, constant, durMs, amp)
            }
        }
        latestOnPetCat(normX)
    }

    val handleTouchCat: ((CatTouchZone, Float, Boolean) -> Unit)? = if (onTouchCat != null) {
        { zone, normX, isDrag ->
            if (zone != CatTouchZone.NONE && canReactToCatTouch()) {
                val now = SystemClock.elapsedRealtime()
                val isFreshEntry = !isDrag || zone != lastTouchZone
                val minIntervalMs = when (zone) {
                    CatTouchZone.TAIL -> 450L
                    CatTouchZone.BELLY, CatTouchZone.PAW -> 300L
                    CatTouchZone.HEAD, CatTouchZone.CHIN, CatTouchZone.BACK -> 170L
                    CatTouchZone.NONE -> Long.MAX_VALUE
                }
                if (isFreshEntry || (now - lastPetHapticAtMs) >= minIntervalMs) {
                    lastPetHapticAtMs = now
                    val (constant, durMs, amp) = catPettingHapticConstant(zone)
                    performDynamicIslandHaptic(hostView, context, constant, durMs, amp)
                }
                lastTouchZone = zone
            }
            latestOnTouchCat?.invoke(zone, normX, isDrag)
        }
    } else {
        null
    }

    val handleReleaseCatTouch: () -> Unit = {
        lastTouchZone = CatTouchZone.NONE
        latestOnReleaseCatTouch()
    }

    val needsSecondTicker = uiState.activeKind == ActiveIslandKind.SCHEDULE_WARNING ||
        uiState.activeKind == ActiveIslandKind.SETTINGS_PREVIEW ||
        uiState.activeKind == ActiveIslandKind.ESSENTIAL_APP
    val animationsEnabled = LocalAnimationsEnabled.current

    LaunchedEffect(needsSecondTicker, animationsEnabled) {
        if (!needsSecondTicker) return@LaunchedEffect
        nowMs = System.currentTimeMillis()
        if (!animationsEnabled) return@LaunchedEffect
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(1_000L)
        }
    }

    CompositionLocalProvider(LocalFocusTheme provides spec.palette) {
        if (!uiState.isEffectivelyExpanded) {
            Box(modifier = Modifier.size(0.dp))
        } else {
            ExpandedLargeIslandOverlay(
                uiState = uiState,
                spec = spec,
                blockerState = blockerState,
                catState = catState,
                nowMs = nowMs,
                anchorGeometry = anchorGeometry,
                isPassThroughTopWindow = isPassThroughTopWindow,
                onCollapse = onSwipeCollapse,
                onOutsideClick = onOutsideClick,
                onStartScheduleNow = onStartScheduleNow,
                onDelayScheduleTenMin = onDelayScheduleTenMin,
                onDismissNotificationSummary = onDismissNotificationSummary,
                onDismissCelebration = onDismissCelebration,
                onReturnToLock = onReturnToLock,
                onPetCat = handlePetCat,
                onFeedCat = onFeedCat,
                onSendButterflies = onSendButterflies,
                onSendBubbles = onSendBubbles,
                onTouchCat = handleTouchCat,
                onReleaseCatTouch = handleReleaseCatTouch
            )
        }
    }
}

@Composable
fun DynamicIslandOverlayRoot(
    uiState: DynamicIslandUiState,
    settings: FocusSettingsState,
    blockerState: NotificationBlockerState,
    catState: FocusCatState = FocusCatState(),
    anchorGeometry: SmallPillAnchorGeometry = SmallPillAnchorGeometry(),
    isPassThroughTopWindow: Boolean = false,
    onIslandClick: () -> Unit,
    onSwipeCollapse: () -> Unit = onIslandClick,
    onOutsideClick: () -> Unit,
    onStartScheduleNow: () -> Unit,
    onDelayScheduleTenMin: () -> Unit = {},
    onDismissNotificationSummary: () -> Unit,
    onDismissCelebration: () -> Unit,
    onReturnToLock: () -> Unit,
    onPetCat: (Float) -> Unit = {},
    onFeedCat: () -> Unit = {},
    onSendButterflies: () -> Unit = {},
    onSendBubbles: () -> Unit = {},
    onTouchCat: ((CatTouchZone, Float, Boolean) -> Unit)? = null,
    onReleaseCatTouch: () -> Unit = {}
) {
    if (uiState.isEffectivelyExpanded) {
        DynamicIslandExpandedOnlyRoot(
            uiState = uiState,
            settings = settings,
            blockerState = blockerState,
            catState = catState,
            anchorGeometry = anchorGeometry,
            isPassThroughTopWindow = isPassThroughTopWindow,
            onSwipeCollapse = onSwipeCollapse,
            onOutsideClick = onOutsideClick,
            onStartScheduleNow = onStartScheduleNow,
            onDelayScheduleTenMin = onDelayScheduleTenMin,
            onDismissNotificationSummary = onDismissNotificationSummary,
            onDismissCelebration = onDismissCelebration,
            onReturnToLock = onReturnToLock,
            onPetCat = onPetCat,
            onFeedCat = onFeedCat,
            onSendButterflies = onSendButterflies,
            onSendBubbles = onSendBubbles,
            onTouchCat = onTouchCat,
            onReleaseCatTouch = onReleaseCatTouch
        )
    } else {
        DynamicIslandSmallOnlyRoot(
            uiState = uiState,
            settings = settings,
            blockerState = blockerState,
            catState = catState,
            onIslandClick = onIslandClick,
            onReturnToLock = onReturnToLock
        )
    }
}

/**
 * Crisp high-DPI Dynamic Island capsule aligned to the front camera punch hole.
 * - Pure black Alignment Guide with crisp white viewfinder brackets & red lens bullseye (for white calibration studio)
 * - Genuine Dot-Matrix LED icons + DotGothic16 typography in Dot theme
 * - Real 3D Ginger Tabby face + live mood/purr wave in Focus Cat mode & suspicious eyes in Quick Return
 * - Zero downward arrows!
 */
@Composable
fun SmallDynamicIslandPill(
    uiState: DynamicIslandUiState,
    settings: FocusSettingsState = FocusSettingsState(),
    spec: DynamicIslandVisualSpec,
    blockerState: NotificationBlockerState,
    catState: FocusCatState = FocusCatState(),
    nowMs: Long,
    scale: Float,
    heightDp: Int = FocusSettingsRepository.DEFAULT_DI_HEIGHT_DP,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = rememberFocusHaptics()
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
        label = "small_island_press"
    )

    val screenWidthDp = LocalConfiguration.current.screenWidthDp.coerceAtLeast(300).toFloat()
    val wProgress = DynamicIslandDimensions.normalizedProgress(scale)
    val hProgress = DynamicIslandDimensions.normalizedHeightProgress(heightDp)
    val pillWidthDp = DynamicIslandDimensions.pillWidthDp(scale, screenWidthDp)
    val pillHeightDp = DynamicIslandDimensions.pillHeightDp(heightDp)
    val pillShape = RoundedCornerShape(50)
    val hPad = (8f + 4.5f * wProgress).dp

    if (uiState.activeKind == ActiveIslandKind.ALIGNMENT_GUIDE) {
        // Pure OLED BLACK calibration pill so it stands out with razor-sharp clarity
        // on the pure WHITE (#FFFFFF) calibration screen!
        // High-contrast bright white focus corner brackets + crisp crimson camera bullseye.
        Box(
            modifier = modifier
                .testTag("dynamic_island_black_calibration_pill")
                .height(pillHeightDp.dp)
                .width(pillWidthDp.dp)
                .clip(pillShape)
                .background(Color.Black)
                .border(width = 1.5.dp, color = Color(0xFF222228), shape = pillShape),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width * 0.5f
                val cy = size.height * 0.5f
                val aimRed = Color(0xFFFF3342)
                val axisLight = Color.White.copy(alpha = 0.32f)
                val bracketWhite = Color.White.copy(alpha = 0.94f)

                val ringRadius = (size.height * 0.28f).coerceIn(5.5.dp.toPx(), 11.dp.toPx())
                val boxHalf = ringRadius + 3.5.dp.toPx()
                val bracketLen = (boxHalf * 0.45f).coerceIn(3.5.dp.toPx(), 6.5.dp.toPx())

                val edgePad = 10.dp.toPx()
                val axisStroke = 1.dp.toPx()
                if (cx - boxHalf - 4.dp.toPx() > edgePad) {
                    drawLine(
                        color = axisLight,
                        start = Offset(edgePad, cy),
                        end = Offset(cx - boxHalf - 3.dp.toPx(), cy),
                        strokeWidth = axisStroke,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = axisLight,
                        start = Offset(cx + boxHalf + 3.dp.toPx(), cy),
                        end = Offset(size.width - edgePad, cy),
                        strokeWidth = axisStroke,
                        cap = StrokeCap.Round
                    )
                }

                // Crisp left/right wing symmetry ticks
                val wingTickX = edgePad + 4.dp.toPx()
                if (wingTickX < cx - boxHalf - 8.dp.toPx()) {
                    val tH = 3.dp.toPx()
                    drawLine(bracketWhite.copy(alpha = 0.65f), Offset(wingTickX, cy - tH), Offset(wingTickX, cy + tH), 1.2.dp.toPx(), StrokeCap.Round)
                    drawLine(bracketWhite.copy(alpha = 0.65f), Offset(size.width - wingTickX, cy - tH), Offset(size.width - wingTickX, cy + tH), 1.2.dp.toPx(), StrokeCap.Round)
                }

                // Top & bottom 12/6 o'clock crimson alignment ticks
                val vTickLen = (size.height * 0.14f).coerceIn(3.dp.toPx(), 5.5.dp.toPx())
                drawLine(aimRed, Offset(cx, 1.5.dp.toPx()), Offset(cx, 1.5.dp.toPx() + vTickLen), 1.6.dp.toPx(), StrokeCap.Round)
                drawLine(aimRed, Offset(cx, size.height - 1.5.dp.toPx()), Offset(cx, size.height - 1.5.dp.toPx() - vTickLen), 1.6.dp.toPx(), StrokeCap.Round)

                // 4 Crisp bright white camera viewfinder corner brackets
                val bStroke = 1.5.dp.toPx()
                val left = cx - boxHalf
                val right = cx + boxHalf
                val top = (cy - boxHalf).coerceAtLeast(3.dp.toPx())
                val bottom = (cy + boxHalf).coerceAtMost(size.height - 3.dp.toPx())

                drawLine(bracketWhite, Offset(left, top), Offset(left + bracketLen, top), bStroke, StrokeCap.Round)
                drawLine(bracketWhite, Offset(left, top), Offset(left, top + bracketLen), bStroke, StrokeCap.Round)
                drawLine(bracketWhite, Offset(right, top), Offset(right - bracketLen, top), bStroke, StrokeCap.Round)
                drawLine(bracketWhite, Offset(right, top), Offset(right, top + bracketLen), bStroke, StrokeCap.Round)
                drawLine(bracketWhite, Offset(left, bottom), Offset(left + bracketLen, bottom), bStroke, StrokeCap.Round)
                drawLine(bracketWhite, Offset(left, bottom), Offset(left, bottom - bracketLen), bStroke, StrokeCap.Round)
                drawLine(bracketWhite, Offset(right, bottom), Offset(right - bracketLen, bottom), bStroke, StrokeCap.Round)
                drawLine(bracketWhite, Offset(right, bottom), Offset(right, bottom - bracketLen), bStroke, StrokeCap.Round)

                // Luminous crimson camera target ring & center reticle dot
                drawCircle(
                    color = aimRed,
                    radius = ringRadius,
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.6.dp.toPx())
                )
                drawCircle(
                    color = Color.White,
                    radius = 1.9.dp.toPx(),
                    center = Offset(cx, cy)
                )
            }
        }
        return
    }

    Box(
        modifier = modifier
            .testTag("small_dynamic_island_pill")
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
                        val step = (5.2f + 1.1f * wProgress).dp.toPx()
                        var x = step * 0.75f
                        while (x < size.width - step * 0.45f) {
                            var y = step * 0.65f
                            while (y < size.height - step * 0.35f) {
                                drawCircle(
                                    color = Color.White.copy(alpha = 0.055f),
                                    radius = 0.65.dp.toPx(),
                                    center = Offset(x, y)
                                )
                                y += step
                            }
                            x += step
                        }
                    }
                }
                .border(width = 0.9.dp, brush = spec.smallPillBorder, shape = pillShape)
                .padding(horizontal = hPad),
            contentAlignment = Alignment.Center
        ) {
            AnimatedContent(
                targetState = uiState.activeKind,
                transitionSpec = {
                    (fadeIn(tween(180)) + scaleIn(initialScale = 0.90f, animationSpec = tween(200)))
                        .togetherWith(fadeOut(tween(130)) + scaleOut(targetScale = 0.94f, animationSpec = tween(130)))
                },
                label = "small_island_mode"
            ) { kind ->
                when (kind) {
                    ActiveIslandKind.FOCUS_CAT -> {
                        SmallFocusCatContent(
                            catState = catState,
                            spec = spec,
                            widthProgress = wProgress,
                            pillHeightDp = pillHeightDp
                        )
                    }
                    ActiveIslandKind.ESSENTIAL_APP -> {
                        val info = uiState.essentialApp
                        if (info != null) {
                            SmallEssentialAppContent(
                                info = info,
                                catState = catState,
                                showSuspiciousCat = settings.dynamicIslandCatEnabled,
                                spec = spec,
                                nowMs = nowMs,
                                widthProgress = wProgress,
                                heightProgress = hProgress,
                                pillWidthDp = pillWidthDp,
                                pillHeightDp = pillHeightDp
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
                                pillHeightDp = pillHeightDp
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
                                pillHeightDp = pillHeightDp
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
                            pillHeightDp = pillHeightDp
                        )
                    }
                    ActiveIslandKind.SETTINGS_PREVIEW -> {
                        SmallSettingsPreviewContent(
                            spec = spec,
                            widthProgress = wProgress,
                            heightProgress = hProgress,
                            pillHeightDp = pillHeightDp
                        )
                    }
                    ActiveIslandKind.QUIZ_CAT,
                    ActiveIslandKind.ALIGNMENT_GUIDE,
                    ActiveIslandKind.NONE -> Unit
                }
            }
        }
    }
}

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
    isDotTheme: Boolean,
    dotGlyph: DotMatrixGlyph,
    materialIcon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String?,
    tint: Color,
    pillHeightDp: Float
) {
    val badgeDp = (pillHeightDp * 0.64f).coerceIn(20f, 29f).dp
    val iconDp = (pillHeightDp * 0.40f).coerceIn(12f, 18f).dp
    Box(
        modifier = Modifier
            .size(badgeDp)
            .clip(CircleShape)
            .background(
                if (isDotTheme) tint.copy(alpha = 0.14f) else tint.copy(alpha = 0.24f)
            )
            .border(
                width = if (isDotTheme) 0.8.dp else 1.0.dp,
                color = tint.copy(alpha = if (isDotTheme) 0.44f else 0.56f),
                shape = CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        if (isDotTheme) {
            DotMatrixGlyphIcon(
                glyph = dotGlyph,
                tint = tint,
                contentDescription = contentDescription,
                unlitAlpha = 0.06f,
                modifier = Modifier.size(iconDp)
            )
        } else {
            Icon(
                imageVector = materialIcon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(iconDp)
            )
        }
    }
}

@Composable
private fun SmallFocusCatContent(
    catState: FocusCatState,
    spec: DynamicIslandVisualSpec,
    widthProgress: Float,
    pillHeightDp: Float
) {
    val isDot = spec.theme == DynamicIslandTheme.DOT
    val headSizeDp = (pillHeightDp * 0.80f).coerceIn(23f, 36f).dp
    val waveWidthDp = (46f + 16f * widthProgress).dp
    val waveHeightDp = (pillHeightDp * 0.56f).coerceIn(16f, 24f).dp

    CompactCameraWingRow(
        widthProgress = widthProgress,
        leftContent = {
            GingerTabbyFaceCanvas(
                catState = catState,
                isSuspiciousMode = false,
                modifier = Modifier.size(headSizeDp)
            )
        },
        rightContent = {
            CatMoodAndPurrWaveBadge(
                catState = catState,
                isDotTheme = isDot,
                accentColor = if (isDot) Color(0xFFFFB86B) else spec.palette.primary,
                modifier = Modifier
                    .width(waveWidthDp)
                    .height(waveHeightDp)
            )
        }
    )
}

@Composable
private fun SmallEssentialAppContent(
    info: DynamicIslandEssentialApp,
    catState: FocusCatState,
    showSuspiciousCat: Boolean,
    spec: DynamicIslandVisualSpec,
    nowMs: Long,
    widthProgress: Float,
    heightProgress: Float,
    pillWidthDp: Float,
    pillHeightDp: Float
) {
    val palette = spec.palette
    val isDot = spec.theme == DynamicIslandTheme.DOT
    val timerText = if (info.isScheduled && info.scheduledEndMs != null && info.scheduledEndMs > 0L) {
        formatCompactCountdown(info.scheduledEndMs - nowMs)
    } else {
        formatCompactElapsed(nowMs - info.sessionStartMs)
    }
    val textSp = (11.5f + 1.4f * widthProgress + 1.1f * heightProgress).coerceIn(11.5f, 14.5f).sp
    val iconTint = if (isDot) Color(0xFFFF3B48) else palette.primary
    val headSizeDp = (pillHeightDp * 0.80f).coerceIn(23f, 36f).dp

    CompactCameraWingRow(
        widthProgress = widthProgress,
        leftContent = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                if (showSuspiciousCat) {
                    // Cat's head replaces the lock icon with suspicious eyes watching the user!
                    GingerTabbyFaceCanvas(
                        catState = catState,
                        isSuspiciousMode = true,
                        modifier = Modifier.size(headSizeDp)
                    )
                } else {
                    SmallIslandIconBadge(
                        isDotTheme = isDot,
                        dotGlyph = DotMatrixGlyph.LOCK,
                        materialIcon = Icons.Filled.Lock,
                        contentDescription = "Return to Focus Lock",
                        tint = iconTint,
                        pillHeightDp = pillHeightDp
                    )
                }
                if (pillWidthDp >= 176f) {
                    Text(
                        text = info.appLabel,
                        fontFamily = if (isDot) DotGothic16 else palette.displayFont,
                        fontSize = (10.5f + 0.7f * heightProgress).sp,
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
                fontFamily = if (isDot) DotGothic16 else palette.numeralFont,
                fontSize = textSp,
                fontWeight = FontWeight.Bold,
                letterSpacing = if (isDot) 0.2.sp else (-0.25).sp,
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
    pillHeightDp: Float
) {
    val palette = spec.palette
    val isDot = spec.theme == DynamicIslandTheme.DOT
    val remainingMs = (warning.startTimeMs - nowMs).coerceAtLeast(0L)
    val countdownText = formatCompactCountdown(remainingMs)
    val textSp = (11.5f + 1.4f * widthProgress + 1.1f * heightProgress).coerceIn(11.5f, 14.5f).sp
    val amberGlow = Color(0xFFFFC145)

    CompactCameraWingRow(
        widthProgress = widthProgress,
        leftContent = {
            SmallIslandIconBadge(
                isDotTheme = isDot,
                dotGlyph = DotMatrixGlyph.CLOCK,
                materialIcon = Icons.Outlined.Schedule,
                contentDescription = "Session Heads-Up",
                tint = amberGlow,
                pillHeightDp = pillHeightDp
            )
        },
        rightContent = {
            Text(
                text = countdownText,
                fontFamily = if (isDot) DotGothic16 else palette.numeralFont,
                fontSize = textSp,
                fontWeight = FontWeight.Bold,
                letterSpacing = if (isDot) 0.2.sp else (-0.25).sp,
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
    pillHeightDp: Float
) {
    val palette = spec.palette
    val isDot = spec.theme == DynamicIslandTheme.DOT
    val accent = celebrationAccentColor(celebration.type, palette)
    val textSp = (11f + 1.2f * widthProgress + 1f * heightProgress).coerceIn(11f, 13.8f).sp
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
            SmallIslandIconBadge(
                isDotTheme = isDot,
                dotGlyph = celebrationDotGlyph(celebration.type),
                materialIcon = celebrationIcon(celebration.type),
                contentDescription = celebration.title,
                tint = accent,
                pillHeightDp = pillHeightDp
            )
        },
        rightContent = {
            Text(
                text = compactLabel,
                fontFamily = if (isDot) DotGothic16 else palette.numeralFont,
                fontSize = textSp,
                fontWeight = FontWeight.Bold,
                letterSpacing = if (isDot) 0.25.sp else (-0.15).sp,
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
    pillHeightDp: Float
) {
    val palette = spec.palette
    val isDot = spec.theme == DynamicIslandTheme.DOT
    val count = blockerState.totalBlockedCount
    val iconTint = if (isDot) Color(0xFFFF3B48) else palette.primary
    val textSp = (11.5f + 1.2f * widthProgress + 1.1f * heightProgress).coerceIn(11.5f, 14f).sp
    val countLabel = if (pillWidthDp >= 166f) "$count NEW" else "$count"

    // Clean, minimal Missed Alerts pill — NO down arrow!
    CompactCameraWingRow(
        widthProgress = widthProgress,
        leftContent = {
            SmallIslandIconBadge(
                isDotTheme = isDot,
                dotGlyph = DotMatrixGlyph.BELL_OFF,
                materialIcon = Icons.Outlined.NotificationsOff,
                contentDescription = "Missed Alerts",
                tint = iconTint,
                pillHeightDp = pillHeightDp
            )
        },
        rightContent = {
            Text(
                text = countLabel,
                fontFamily = if (isDot) DotGothic16 else palette.numeralFont,
                fontSize = textSp,
                fontWeight = FontWeight.Bold,
                letterSpacing = if (isDot) 0.25.sp else 0.sp,
                color = palette.textPrimary,
                maxLines = 1,
                softWrap = false,
                style = TextStyle(fontFeatureSettings = "tnum")
            )
        }
    )
}

@Composable
private fun SmallSettingsPreviewContent(
    spec: DynamicIslandVisualSpec,
    widthProgress: Float,
    heightProgress: Float,
    pillHeightDp: Float
) {
    val palette = spec.palette
    val isDot = spec.theme == DynamicIslandTheme.DOT
    val iconTint = if (isDot) Color(0xFFFF3B48) else palette.primary
    val textSp = (11.5f + 1.4f * widthProgress + 1.1f * heightProgress).coerceIn(11.5f, 14.5f).sp

    CompactCameraWingRow(
        widthProgress = widthProgress,
        leftContent = {
            SmallIslandIconBadge(
                isDotTheme = isDot,
                dotGlyph = DotMatrixGlyph.LOCK,
                materialIcon = Icons.Filled.Lock,
                contentDescription = "Live preview",
                tint = iconTint,
                pillHeightDp = pillHeightDp
            )
        },
        rightContent = {
            Text(
                text = "05:00",
                fontFamily = if (isDot) DotGothic16 else palette.numeralFont,
                fontSize = textSp,
                fontWeight = FontWeight.Bold,
                letterSpacing = if (isDot) 0.2.sp else (-0.25).sp,
                color = palette.textPrimary,
                maxLines = 1,
                softWrap = false,
                style = TextStyle(fontFeatureSettings = "tnum")
            )
        }
    )
}

/**
 * Modern fluid-elastic Expanded Dynamic Island overlay:
 * - Zero black leftover pill in the cutout: ONLY the expanded island card itself is rendered!
 * - Zero top-left flash: runs in its own dedicated WindowManager window while blooming smoothly
 *   out of the exact small-pill anchor width, Y position, and capsule corner radius using lively
 *   spring physics + staggered content reveal + rubber-band swipe-up collapse.
 * - For Unlock Quiz (`QUIZ_CAT`), collapses its dimensions tightly around the Ginger Tabby cat ONLY
 *   with zero extra chrome or text.
 */
@Composable
private fun ExpandedLargeIslandOverlay(
    uiState: DynamicIslandUiState,
    spec: DynamicIslandVisualSpec,
    blockerState: NotificationBlockerState,
    catState: FocusCatState,
    nowMs: Long,
    anchorGeometry: SmallPillAnchorGeometry,
    isPassThroughTopWindow: Boolean,
    onCollapse: () -> Unit,
    onOutsideClick: () -> Unit,
    onStartScheduleNow: () -> Unit,
    onDelayScheduleTenMin: () -> Unit,
    onDismissNotificationSummary: () -> Unit,
    onDismissCelebration: () -> Unit,
    onReturnToLock: () -> Unit,
    onPetCat: (Float) -> Unit,
    onFeedCat: () -> Unit,
    onSendButterflies: () -> Unit = {},
    onSendBubbles: () -> Unit = {},
    onTouchCat: ((CatTouchZone, Float, Boolean) -> Unit)? = null,
    onReleaseCatTouch: () -> Unit = {}
) {
    val palette = spec.palette
    val haptics = rememberFocusHaptics()
    val scope = rememberCoroutineScope()
    val hostView = LocalView.current
    val density = LocalDensity.current
    val outsideInteraction = remember { MutableInteractionSource() }
    val cardInteraction = remember { MutableInteractionSource() }
    val isQuizJudge = uiState.activeKind == ActiveIslandKind.QUIZ_CAT
    val canCollapse = uiState.canCollapse

    val anchorTopDp = anchorGeometry.topDp.coerceAtLeast(4f)
    val anchorWidthDp = anchorGeometry.widthDp.coerceAtLeast(88f)
    val anchorHeightDp = anchorGeometry.heightDp.coerceAtLeast(24f)
    val expandedTopDp = if (isQuizJudge) {
        (anchorTopDp + anchorHeightDp + 4f).coerceIn(32f, 84f)
    } else {
        anchorTopDp
    }

    val targetCardWidthDp = if (isQuizJudge) {
        140f
    } else {
        (anchorGeometry.screenWidthDp - 32f).coerceIn(264f, 392f)
    }
    val screenWidthDp = anchorGeometry.screenWidthDp.coerceAtLeast(targetCardWidthDp + 16f)
    val anchorCenterXDp = (anchorGeometry.leftDp + anchorWidthDp * 0.5f)
        .coerceIn(anchorWidthDp * 0.5f, screenWidthDp - anchorWidthDp * 0.5f)
    val targetCenterXDp = screenWidthDp * 0.5f

    val shellProgress = remember { Animatable(0.04f) }
    val contentProgress = remember { Animatable(0f) }
    val scrimProgress = remember { Animatable(0f) }
    val dragSnapBackAnim = remember { Animatable(0f) }
    var liveDragUpPx by remember { mutableFloatStateOf(0f) }
    var isDraggingUp by remember { mutableStateOf(false) }
    var isClosing by remember { mutableStateOf(false) }
    var frozenStartOpen by remember { mutableFloatStateOf(1f) }
    var closeAnimStarted by remember { mutableStateOf(false) }

    val latestOnCollapse by rememberUpdatedState(onCollapse)
    val latestOnOutsideClick by rememberUpdatedState(onOutsideClick)
    val latestCanCollapse by rememberUpdatedState(canCollapse)

    LaunchedEffect(uiState.activeKind) {
        isClosing = false
        closeAnimStarted = false
        isDraggingUp = false
        liveDragUpPx = 0f
        dragSnapBackAnim.snapTo(0f)
        shellProgress.snapTo(0.04f)
        contentProgress.snapTo(0f)
        scrimProgress.snapTo(0f)

        launch {
            scrimProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 190, easing = FastOutSlowInEasing)
            )
        }
        launch {
            shellProgress.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = 0.82f,
                    stiffness = 460f
                )
            )
        }
        launch {
            contentProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = 180,
                    delayMillis = 40,
                    easing = CubicBezierEasing(0.20f, 0.92f, 0.28f, 1f)
                )
            )
        }
    }

    val dragRangePx = with(density) { 145.dp.toPx() }.coerceAtLeast(1f)
    fun currentLiveOpenP(): Float {
        if (isClosing) {
            return if (!closeAnimStarted) frozenStartOpen else shellProgress.value.coerceIn(0f, 1.045f)
        }
        val activeDrag = if (isDraggingUp) liveDragUpPx else dragSnapBackAnim.value
        val frac = ((-activeDrag) / dragRangePx).coerceIn(0f, 1f)
        return (shellProgress.value - frac).coerceIn(0f, 1.045f)
    }

    val c = contentProgress.value.coerceIn(0f, 1f)
    val s = scrimProgress.value.coerceIn(0f, 1f)
    val dragUpPx = if (isDraggingUp) liveDragUpPx else dragSnapBackAnim.value
    val dragCollapseFrac = if (isClosing) 0f else ((-dragUpPx) / dragRangePx).coerceIn(0f, 1f)
    val openP = currentLiveOpenP()
    val posP = openP.coerceIn(0f, 1f)
    val overshoot = (openP - 1f).coerceAtLeast(0f)
    // Width leads on open and preserves horizontal pill silhouette during close (prevents boxy mid-frames)
    val widthT = (1f - (1f - posP).pow(2.1f)) + overshoot
    val heightT = posP.pow(1.32f) + overshoot

    fun animateCloseAndRun(onFinished: () -> Unit) {
        if (isClosing || !latestCanCollapse) return
        val startOpen = currentLiveOpenP().coerceIn(0f, 1f)
        frozenStartOpen = startOpen
        closeAnimStarted = false
        isDraggingUp = false
        liveDragUpPx = 0f
        isClosing = true
        scope.launch {
            dragSnapBackAnim.snapTo(0f)
            if (startOpen > 0.03f) {
                shellProgress.snapTo(startOpen)
                closeAnimStarted = true
                launch {
                    contentProgress.animateTo(
                        targetValue = 0f,
                        animationSpec = tween(durationMillis = 85, easing = CubicBezierEasing(0.4f, 0f, 1f, 1f))
                    )
                }
                launch {
                    scrimProgress.animateTo(
                        targetValue = 0f,
                        animationSpec = tween(durationMillis = 190, easing = FastOutSlowInEasing)
                    )
                }
                shellProgress.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(
                        dampingRatio = 0.88f,
                        stiffness = 540f,
                        visibilityThreshold = 0.004f
                    )
                )
            } else {
                shellProgress.snapTo(0f)
                contentProgress.snapTo(0f)
                scrimProgress.snapTo(0f)
                closeAnimStarted = true
            }
            onFinished()
        }
    }

    val latestTriggerSwipeCollapse by rememberUpdatedState(newValue = {
        animateCloseAndRun(latestOnCollapse)
    })

    val anchorWidthPx = with(density) { anchorWidthDp.dp.toPx() }
    val anchorHeightPx = with(density) { anchorHeightDp.dp.toPx() }
    val curCenterXDp = anchorCenterXDp + (targetCenterXDp - anchorCenterXDp) * posP
    val curWidthDp = (anchorWidthDp + (targetCardWidthDp - anchorWidthDp) * widthT)
        .coerceAtLeast(anchorWidthDp)
    val curLeftDp = (curCenterXDp - curWidthDp * 0.5f)
        .coerceIn(4f, (screenWidthDp - curWidthDp - 4f).coerceAtLeast(4f))
    val currentTopDp = (anchorTopDp + (expandedTopDp - anchorTopDp) * posP +
        (dragUpPx / density.density) * 0.08f).coerceAtLeast(0f)

    // Smooth capsule corner radius morph from cutout pill -> expanded card
    val anchorCornerDp = anchorHeightDp * 0.5f
    val targetCornerDp = if (isQuizJudge) 28f else 36f
    val dynamicCornerDp = (anchorCornerDp + (targetCornerDp - anchorCornerDp) * posP).dp
    val cardShape = RoundedCornerShape(dynamicCornerDp)

    val swipeUpModifier = if (canCollapse) {
        Modifier.pointerInput(canCollapse) {
            val collapseDistPx = with(density) { 30.dp.toPx() }
            val velocityTracker = VelocityTracker()
            var rawDragY = 0f
            detectVerticalDragGestures(
                onDragStart = {
                    if (!isClosing) {
                        velocityTracker.resetTracking()
                        rawDragY = dragSnapBackAnim.value
                        isDraggingUp = true
                        liveDragUpPx = rawDragY
                    }
                },
                onDragEnd = {
                    if (isClosing) return@detectVerticalDragGestures
                    val vy = velocityTracker.calculateVelocity().y
                    val draggedEnough = -rawDragY >= collapseDistPx
                    val flickedUp = vy <= -320f && -rawDragY >= 8f
                    if (draggedEnough || flickedUp) {
                        haptics.tick()
                        latestTriggerSwipeCollapse()
                    } else {
                        val snapStart = rawDragY
                        isDraggingUp = false
                        liveDragUpPx = 0f
                        scope.launch {
                            dragSnapBackAnim.snapTo(snapStart)
                            dragSnapBackAnim.animateTo(
                                targetValue = 0f,
                                animationSpec = spring(
                                    dampingRatio = 0.68f,
                                    stiffness = 500f
                                )
                            )
                        }
                    }
                },
                onDragCancel = {
                    if (isClosing) return@detectVerticalDragGestures
                    val vy = velocityTracker.calculateVelocity().y
                    if (-rawDragY >= collapseDistPx || (vy <= -320f && -rawDragY >= 8f)) {
                        haptics.tick()
                        latestTriggerSwipeCollapse()
                    } else {
                        val snapStart = rawDragY
                        isDraggingUp = false
                        liveDragUpPx = 0f
                        scope.launch {
                            dragSnapBackAnim.snapTo(snapStart)
                            dragSnapBackAnim.animateTo(0f, spring(dampingRatio = 0.72f, stiffness = 500f))
                        }
                    }
                },
                onVerticalDrag = { change, dragAmount ->
                    if (isClosing) return@detectVerticalDragGestures
                    if (dragAmount < 0f || rawDragY < 0f) {
                        rawDragY = (rawDragY + dragAmount).coerceIn(-dragRangePx * 1.1f, 0f)
                        liveDragUpPx = rawDragY
                        velocityTracker.addPosition(change.uptimeMillis, Offset(0f, rawDragY))
                        if ((-rawDragY) / dragRangePx >= 0.94f) {
                            haptics.tick()
                            latestTriggerSwipeCollapse()
                        }
                    }
                }
            )
        }
    } else {
        Modifier
    }

    val rootModifier = when {
        isQuizJudge -> Modifier.padding(bottom = 8.dp)
        isPassThroughTopWindow -> Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp)
            .then(swipeUpModifier)
        else -> Modifier
            .fillMaxSize()
            .background(spec.scrimColor.copy(alpha = spec.scrimColor.alpha * s * posP))
            .then(swipeUpModifier)
            .clickable(
                interactionSource = outsideInteraction,
                indication = null
            ) {
                if (latestCanCollapse) {
                    haptics.tick()
                    animateCloseAndRun(latestOnOutsideClick)
                }
            }
    }

    Box(modifier = rootModifier) {
        val curWPx = with(density) { curWidthDp.dp.roundToPx() }.coerceAtLeast(1)
        val cutoutClearanceTopDp = (anchorHeightDp + 6f).coerceIn(28f, 44f).dp
        val visualFade = (posP / 0.45f).coerceIn(0f, 1f)
        val capsuleFill = lerp(
            Color.Black,
            if (isQuizJudge) spec.largeCardFill else spec.largeCardFill,
            visualFade
        )

        val cardPositionModifier = if (isQuizJudge) {
            // Quiz Judge lives in a WRAP_CONTENT centered WindowManager container; keep x offset 0!
            Modifier
                .align(Alignment.TopCenter)
                .padding(top = currentTopDp.dp)
        } else if (isPassThroughTopWindow) {
            Modifier
                .align(Alignment.TopStart)
                .padding(top = currentTopDp.dp)
                .offset { IntOffset(with(density) { curLeftDp.dp.roundToPx() }, 0) }
        } else {
            // expandedOverlayContainer permanently anchors at (0, 0) MATCH_PARENT; use direct coordinates.
            Modifier
                .align(Alignment.TopStart)
                .offset {
                    IntOffset(
                        x = with(density) { curLeftDp.dp.roundToPx() },
                        y = with(density) { currentTopDp.dp.roundToPx() }
                    )
                }
        }

        Box(
            modifier = cardPositionModifier
                .shadow(
                    elevation = ((if (isQuizJudge) 16f else 22f) * posP).dp,
                    shape = cardShape,
                    ambientColor = Color.Black.copy(alpha = 0.72f),
                    spotColor = Color.Black.copy(alpha = 0.85f)
                )
                .clip(cardShape)
                .background(capsuleFill)
                .then(
                    if (!isQuizJudge && posP < 0.35f) {
                        val borderAlpha = ((1f - posP / 0.35f) * 0.16f).coerceIn(0f, 0.16f)
                        Modifier.border(0.85.dp, Color.White.copy(alpha = borderAlpha), cardShape)
                    } else {
                        Modifier
                    }
                )
                .drawBehind {
                    if (visualFade > 0.02f) {
                        if (isQuizJudge) {
                            // Ultra-clean obsidian stage for cat-only Quiz Judge
                            drawRect(
                                brush = Brush.verticalGradient(
                                    0f to Color.White.copy(alpha = 0.05f * visualFade),
                                    0.30f to Color.Transparent
                                )
                            )
                        } else if (spec.theme == DynamicIslandTheme.DOT) {
                            val step = 11.dp.toPx()
                            var x = step * 0.75f
                            while (x < size.width - step * 0.45f) {
                                var y = step * 0.75f
                                while (y < size.height - step * 0.45f) {
                                    drawCircle(
                                        color = Color.White.copy(alpha = 0.036f * visualFade),
                                        radius = 0.75.dp.toPx(),
                                        center = Offset(x, y)
                                    )
                                    y += step
                                }
                                x += step
                            }
                            drawRect(
                                brush = Brush.verticalGradient(
                                    0f to Color.White.copy(alpha = 0.06f * visualFade),
                                    0.22f to Color.Transparent
                                )
                            )
                        } else {
                            drawRect(
                                brush = Brush.verticalGradient(
                                    0f to palette.primary.copy(alpha = 0.14f * visualFade),
                                    0.34f to Color.Transparent
                                )
                            )
                        }
                    }
                }
                .drawWithContent {
                    drawContent()
                    if (visualFade > 0.02f) {
                        val cPx = dynamicCornerDp.toPx()
                        drawRoundRect(
                            brush = spec.largeCardBorder,
                            cornerRadius = CornerRadius(cPx, cPx),
                            style = Stroke(width = 1.dp.toPx()),
                            alpha = visualFade
                        )
                    }
                }
                .clickable(
                    interactionSource = cardInteraction,
                    indication = null
                ) {
                    // Consume background taps
                }
        ) {
            Box(
                modifier = Modifier.layout { measurable, _ ->
                    val targetWPx = with(density) { targetCardWidthDp.dp.roundToPx() }.coerceAtLeast(1)
                    val placeable = measurable.measure(
                        Constraints(
                            minWidth = targetWPx,
                            maxWidth = targetWPx,
                            minHeight = 0,
                            maxHeight = Constraints.Infinity
                        )
                    )
                    val fullH = placeable.height.toFloat().coerceAtLeast(anchorHeightPx)
                    val curH = (anchorHeightPx + (fullH - anchorHeightPx) * heightT)
                        .roundToInt()
                        .coerceAtLeast(anchorHeightPx.roundToInt().coerceAtLeast(1))
                    layout(curWPx, curH) {
                        val dx = ((curWPx - placeable.width) / 2f).roundToInt()
                        val dy = if (isQuizJudge) {
                            ((curH - placeable.height) / 2f).roundToInt().coerceAtMost(0)
                        } else {
                            0
                        }
                        placeable.placeRelative(dx, dy)
                    }
                }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = if (isQuizJudge) 10.dp else 18.dp,
                            end = if (isQuizJudge) 10.dp else 18.dp,
                            top = if (isQuizJudge) 10.dp else cutoutClearanceTopDp,
                            bottom = if (isQuizJudge) 10.dp else 16.dp
                        )
                        .graphicsLayer {
                            val contentReveal = (c * (1f - dragCollapseFrac * 1.85f)).coerceIn(0f, 1f)
                            alpha = contentReveal
                            val subtleScale = 0.96f + 0.04f * contentReveal
                            scaleX = subtleScale
                            scaleY = subtleScale
                            translationY = (1f - contentReveal) * -6f * density.density
                        },
                    verticalArrangement = Arrangement.spacedBy(if (isQuizJudge) 0.dp else 12.dp)
                ) {
                when (uiState.activeKind) {
                    ActiveIslandKind.FOCUS_CAT -> {
                        LargeFocusCatHabitatContent(
                            catState = catState,
                            spec = spec,
                            onPet = onPetCat,
                            onFeed = onFeedCat,
                            onSendButterflies = onSendButterflies,
                            onSendBubbles = onSendBubbles,
                            onTouchCat = onTouchCat,
                            onReleaseTouch = onReleaseCatTouch
                        )
                    }
                    ActiveIslandKind.QUIZ_CAT -> {
                        LargeQuizJudgeCatContent(
                            catState = catState,
                            onPet = onPetCat
                        )
                    }
                    ActiveIslandKind.ESSENTIAL_APP -> {
                        val essential = uiState.essentialApp
                        if (essential != null) {
                            LargeEssentialAppCatReturnContent(
                                essentialApp = essential,
                                catState = catState,
                                spec = spec,
                                nowMs = nowMs,
                                onPet = onPetCat,
                                onReturnToLock = { animateCloseAndRun(onReturnToLock) }
                            )
                        }
                    }
                    ActiveIslandKind.SCHEDULE_WARNING -> {
                        val warning = uiState.scheduleWarning
                        if (warning != null) {
                            LargeScheduleWarningCardContent(
                                warning = warning,
                                spec = spec,
                                nowMs = nowMs,
                                onStartNow = { animateCloseAndRun(onStartScheduleNow) },
                                onDelayTenMin = { animateCloseAndRun(onDelayScheduleTenMin) }
                            )
                        }
                    }
                    ActiveIslandKind.NOTIFICATION_SUMMARY -> {
                        LargeNotificationSummaryCardContent(
                            blockerState = blockerState,
                            spec = spec,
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
                            onCollapse = { animateCloseAndRun(onCollapse) }
                        )
                    }
                    ActiveIslandKind.ALIGNMENT_GUIDE,
                    ActiveIslandKind.NONE -> Unit
                }

                // Subtle swipe-up pill handle indicator for collapsible islands (NOT an arrow!)
                if (canCollapse) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .width(34.dp)
                                .height(3.5.dp)
                                .clip(RoundedCornerShape(50))
                                .background(Color.White.copy(alpha = 0.22f))
                        )
                    }
                }
            }
            }
        }
    }
}
