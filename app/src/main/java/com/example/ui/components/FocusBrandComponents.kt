package com.example.ui.components

import android.view.View
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalFocusTheme
import com.example.ui.theme.PureWhite
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

fun View.performClockTickHaptic() {
    performFocusTick()
}

fun View.performKeyTapHaptic() {
    performFocusTap()
}

private val PillTopSheenColor = Color(0x26FFFFFF)

/**
 * Spring scale feedback helper tuned for crisp 120Hz button and card interactions.
 */
@Composable
fun rememberSpringPressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.96f
): Float {
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = 0.82f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "spring_press_scale"
    )
    return scale
}

/**
 * Solar Eclipse Precision Ring emblem for FocusLock, matching the launcher icon.
 *
 * A crisp notched outer ring frames a floating focal dot and a luminous inner
 * eclipse crescent. Adapts cleanly across themes with zero blue cast, and opens
 * smoothly via [openProgress] (0f = locked focus, 1f = unlocked).
 */
@Composable
fun FocusLockEmblem(
    modifier: Modifier = Modifier,
    size: Dp = 128.dp,
    showAmbientGlow: Boolean = true,
    openProgress: Float = 0f,
    accentOverride: Color? = null
) {
    val palette = LocalFocusTheme.current
    val crescentLight = when {
        accentOverride != null -> accentOverride
        palette.isLiquidGlass -> Color(0xFFF5A623)
        else -> palette.primary
    }
    val crescentDeep = when {
        accentOverride != null -> accentOverride.copy(alpha = 0.72f)
        palette.isLiquidGlass -> Color(0xFFE05316)
        else -> palette.primaryDeep
    }
    val ringColor = palette.textPrimary
    val clampedOpen = openProgress.coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .size(size)
            .drawWithCache {
                val w = this.size.width
                val h = this.size.height
                val center = Offset(w / 2f, h / 2f)
                val unit = minOf(w, h) / 108f

                val glowRadius = 52f * unit
                val glowBrush = if (showAmbientGlow) {
                    Brush.radialGradient(
                        colors = listOf(
                            crescentLight.copy(alpha = 0.22f),
                            crescentDeep.copy(alpha = 0.10f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = glowRadius
                    )
                } else {
                    null
                }

                val crescentPath = Path()
                val ringRadius = 32.5f * unit
                val ringTopLeft = Offset(center.x - ringRadius, center.y - ringRadius)
                val ringSize = Size(ringRadius * 2f, ringRadius * 2f)
                val ringStroke = Stroke(width = 4.6f * unit, cap = StrokeCap.Butt)

                fun buildEclipseCrescent(
                    path: Path,
                    outerR: Float,
                    innerR: Float,
                    innerOffsetX: Float,
                    rotationDeg: Float,
                    steps: Int = 44
                ) {
                    path.reset()
                    // Crescent spans symmetrically around 180 deg (left side), tapering to crisp tips
                    val halfSpanDeg = 132f
                    val centerDeg = 180f + rotationDeg
                    val startDeg = centerDeg - halfSpanDeg
                    val endDeg = centerDeg + halfSpanDeg

                    // Outer arc from top tip around left side to bottom tip
                    for (s in 0..steps) {
                        val t = s.toFloat() / steps.toFloat()
                        val deg = startDeg + (endDeg - startDeg) * t
                        val rad = deg * PI / 180.0
                        val x = center.x + (outerR * cos(rad)).toFloat()
                        val y = center.y + (outerR * sin(rad)).toFloat()
                        if (s == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    // Inner offset arc curving back from bottom tip to top tip
                    for (s in steps downTo 0) {
                        val t = s.toFloat() / steps.toFloat()
                        val deg = startDeg + (endDeg - startDeg) * t
                        val rad = deg * PI / 180.0
                        val taper = sin(t * PI).toFloat()
                        val r = innerR + (outerR - innerR) * (1f - taper)
                        val shiftX = innerOffsetX * taper
                        val x = center.x + shiftX + (r * cos(rad)).toFloat()
                        val y = center.y + (r * sin(rad)).toFloat()
                        path.lineTo(x, y)
                    }
                    path.close()
                }

                onDrawBehind {
                    if (glowBrush != null) {
                        drawCircle(
                            brush = glowBrush,
                            radius = glowRadius * (1f + clampedOpen * 0.22f),
                            center = center
                        )
                    }

                    // 1. Crisp outer precision ring with right-side notch (widens smoothly on unlock)
                    val notchHalfAngle = 18f + clampedOpen * 22f
                    drawArc(
                        color = ringColor.copy(alpha = 0.96f),
                        startAngle = notchHalfAngle,
                        sweepAngle = 360f - notchHalfAngle * 2f,
                        useCenter = false,
                        topLeft = ringTopLeft,
                        size = ringSize,
                        style = ringStroke
                    )

                    // 2. Luminous inner solar eclipse crescent
                    val outerCrescentR = (23.2f + clampedOpen * 2.0f) * unit
                    val innerCrescentR = (14.4f + clampedOpen * 2.5f) * unit
                    val crescentRotation = clampedOpen * 24f

                    buildEclipseCrescent(
                        path = crescentPath,
                        outerR = outerCrescentR,
                        innerR = innerCrescentR,
                        innerOffsetX = 2.8f * unit,
                        rotationDeg = crescentRotation
                    )

                    val crescentBrush = Brush.linearGradient(
                        colors = listOf(crescentLight, crescentDeep),
                        start = Offset(center.x, center.y - outerCrescentR),
                        end = Offset(center.x - outerCrescentR * 0.4f, center.y + outerCrescentR)
                    )
                    drawPath(path = crescentPath, brush = crescentBrush)

                    // 3. Precision focal dot nestled in the right notch (glides gently outward on unlock)
                    val dotCenterX = center.x + ringRadius + clampedOpen * 5.0f * unit
                    val dotRadius = (5.0f + clampedOpen * 0.9f) * unit
                    if (clampedOpen > 0.01f) {
                        drawCircle(
                            color = crescentLight.copy(alpha = 0.28f * clampedOpen),
                            radius = dotRadius * 1.9f,
                            center = Offset(dotCenterX, center.y)
                        )
                    }
                    drawCircle(
                        color = if (accentOverride != null && clampedOpen > 0.5f) accentOverride else ringColor,
                        radius = dotRadius,
                        center = Offset(dotCenterX, center.y)
                    )
                }
            }
    )
}

enum class FocusNavIconKind {
    FOCUS,
    SCHEDULE,
    STATS
}

@Immutable
data class PillNavTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
    val iconKind: FocusNavIconKind = FocusNavIconKind.FOCUS
)

/**
 * Split iOS-style floating navigation bar:
 * - Left: Compact 3-tab floating pill (Focus, Schedule, Stats) with elastic rubber-band
 *   indicator synced to pager swipe gestures.
 * - Right: Detached icon-only circular Settings button separated by a crisp gap.
 *
 * Switching between the 3-tab pill and the Settings circle triggers a smooth magnetic
 * pull animation where the pill's right edge stretches subtly toward the Settings circle
 * while the Settings circle glides leftward toward the pill before settling cleanly apart.
 */
@Composable
fun FloatingPillBottomBar(
    tabs: List<PillNavTab>,
    selectedIndex: Int,
    pagerPositionProvider: () -> Float,
    onSelectTab: (Int) -> Unit,
    isSettingsSelected: Boolean = false,
    onSelectSettings: () -> Unit = {},
    modifier: Modifier = Modifier,
    isPagerDragged: Boolean = false
) {
    val palette = LocalFocusTheme.current
    val haptics = rememberFocusHaptics()
    val pillShape = remember { RoundedCornerShape(50) }
    val indicatorShape = remember { RoundedCornerShape(50) }
    val tabCount = tabs.size.coerceAtLeast(1)
    val maxIdx = (tabCount - 1).coerceAtLeast(0).toFloat()
    val currentSelected by rememberUpdatedState(selectedIndex)
    val currentIsSettings by rememberUpdatedState(isSettingsSelected)
    val currentOnSelect by rememberUpdatedState(onSelectTab)
    var lastScrubbedIndex by remember { mutableIntStateOf(selectedIndex) }

    // Asymmetric leading/trailing edge springs for crisp iOS-style rubber-band pill morph
    val leftEdge = remember { Animatable(selectedIndex.toFloat()) }
    val rightEdge = remember { Animatable((selectedIndex + 1).toFloat()) }

    // Smooth blend between the 3-tab pill (0f) and the detached Settings circle (1f)
    val settingsProgress by animateFloatAsState(
        targetValue = if (isSettingsSelected) 1f else 0f,
        animationSpec = spring(
            dampingRatio = 0.80f,
            stiffness = 380f
        ),
        label = "settings_nav_blend"
    )

    // Magnetic liquid pull pulse when crossing the gap between main pill and Settings circle
    val magneticPull = remember { Animatable(0f) }
    var hasInitializedSettingsState by remember { androidx.compose.runtime.mutableStateOf(false) }
    LaunchedEffect(isSettingsSelected) {
        if (!hasInitializedSettingsState) {
            hasInitializedSettingsState = true
            return@LaunchedEffect
        }
        magneticPull.snapTo(0f)
        magneticPull.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = 0.72f,
                stiffness = 620f
            )
        )
        magneticPull.animateTo(
            targetValue = 0f,
            animationSpec = spring(
                dampingRatio = 0.78f,
                stiffness = 320f
            )
        )
    }

    val settingsGearRotation by animateFloatAsState(
        targetValue = if (isSettingsSelected) 48f else 0f,
        animationSpec = spring(
            dampingRatio = 0.76f,
            stiffness = 340f
        ),
        label = "settings_gear_rotation"
    )

    fun computeLiveDragSpan(pagerPos: Float): Pair<Float, Float> {
        val clamped = pagerPos.coerceIn(0f, maxIdx)
        val frac = clamped - kotlin.math.floor(clamped)
        val swipeStretch = kotlin.math.sin(frac * Math.PI).toFloat() * 0.28f
        val halfStretch = swipeStretch * 0.5f
        val l = (clamped - halfStretch).coerceIn(0f, maxIdx)
        val r = (clamped + 1f + halfStretch).coerceIn(l + 0.85f, tabCount.toFloat())
        return l to r
    }

    LaunchedEffect(selectedIndex, isPagerDragged, isSettingsSelected) {
        if (isSettingsSelected) {
            // Pull active span gracefully toward the right edge as focus hands off to Settings
            val targetRight = tabCount.toFloat()
            val targetLeft = (tabCount - 1).coerceAtLeast(0).toFloat()
            coroutineScope {
                launch {
                    rightEdge.animateTo(
                        targetRight,
                        spring(dampingRatio = 0.82f, stiffness = 460f)
                    )
                }
                launch {
                    leftEdge.animateTo(
                        targetLeft,
                        spring(dampingRatio = 0.86f, stiffness = 300f)
                    )
                }
            }
        } else if (isPagerDragged) {
            snapshotFlow { pagerPositionProvider().coerceIn(0f, maxIdx) }.collect { pos ->
                val (l, r) = computeLiveDragSpan(pos)
                leftEdge.snapTo(l)
                rightEdge.snapTo(r)
            }
        } else {
            val targetLeft = selectedIndex.toFloat()
            val targetRight = (selectedIndex + 1).toFloat()
            val leadSpring = spring<Float>(dampingRatio = 0.80f, stiffness = 540f)
            val trailSpring = spring<Float>(dampingRatio = 0.86f, stiffness = 250f)

            val movingRight = targetRight > rightEdge.value + 0.01f ||
                (targetLeft > leftEdge.value + 0.01f && targetRight >= rightEdge.value - 0.01f)
            val movingLeft = targetLeft < leftEdge.value - 0.01f ||
                (targetRight < rightEdge.value - 0.01f && targetLeft <= leftEdge.value + 0.01f)

            when {
                movingRight && !movingLeft -> {
                    coroutineScope {
                        launch { rightEdge.animateTo(targetRight, leadSpring) }
                        launch { leftEdge.animateTo(targetLeft, trailSpring) }
                    }
                }
                movingLeft && !movingRight -> {
                    coroutineScope {
                        launch { leftEdge.animateTo(targetLeft, leadSpring) }
                        launch { rightEdge.animateTo(targetRight, trailSpring) }
                    }
                }
                else -> {
                    coroutineScope {
                        launch { leftEdge.animateTo(targetLeft, leadSpring) }
                        launch { rightEdge.animateTo(targetRight, leadSpring) }
                    }
                }
            }
        }
    }

    val surfaceBgModifier = remember(palette) {
        when {
            palette.isLiquidGlass -> Modifier
                .shadow(
                    elevation = 18.dp,
                    shape = pillShape,
                    ambientColor = Color.Black.copy(alpha = 0.78f),
                    spotColor = Color.Black.copy(alpha = 0.90f)
                )
                .clip(pillShape)
                .background(Color(0xC207090D), pillShape)
                .drawWithCache {
                    val strokeW = 1.dp.toPx()
                    val innerW = 3.dp.toPx()
                    onDrawWithContent {
                        val r = CornerRadius(size.height / 2f, size.height / 2f)
                        val diagEnd = Offset(size.width.coerceAtLeast(1f), size.height.coerceAtLeast(1f))
                        // Subtle upper meniscus sheen (crystal clear dark interior, no milky haze)
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                0.00f to Color.White.copy(alpha = 0.11f),
                                0.22f to Color.White.copy(alpha = 0.02f),
                                0.78f to Color.Black.copy(alpha = 0.16f),
                                1.00f to Color.White.copy(alpha = 0.045f)
                            ),
                            cornerRadius = r
                        )
                        drawContent()
                        // Soft inner caustic bevel for real blown-glass thickness
                        drawRoundRect(
                            brush = Brush.linearGradient(
                                0.00f to Color.White.copy(alpha = 0.15f),
                                0.24f to Color.White.copy(alpha = 0.03f),
                                0.55f to Color.Transparent,
                                0.80f to Color.White.copy(alpha = 0.03f),
                                1.00f to Color.White.copy(alpha = 0.11f),
                                start = Offset.Zero,
                                end = diagEnd
                            ),
                            cornerRadius = r,
                            style = Stroke(width = innerW)
                        )
                        // Razor-sharp curved studio specular rim
                        drawRoundRect(
                            brush = Brush.linearGradient(
                                0.00f to Color.White.copy(alpha = 0.80f),
                                0.20f to Color.White.copy(alpha = 0.26f),
                                0.46f to Color.White.copy(alpha = 0.08f),
                                0.64f to Color.White.copy(alpha = 0.08f),
                                0.84f to Color.White.copy(alpha = 0.20f),
                                1.00f to Color.White.copy(alpha = 0.48f),
                                start = Offset.Zero,
                                end = diagEnd
                            ),
                            cornerRadius = r,
                            style = Stroke(width = strokeW)
                        )
                    }
                }
            palette.isNothingDot -> Modifier
                .shadow(
                    elevation = 12.dp,
                    shape = pillShape,
                    ambientColor = Color.Black.copy(alpha = 0.72f),
                    spotColor = Color.Black.copy(alpha = 0.85f)
                )
                .clip(pillShape)
                .background(palette.pillGlassFill, pillShape)
                .drawWithCache {
                    val strokeW = 0.9.dp.toPx()
                    onDrawWithContent {
                        val r = CornerRadius(size.height / 2f, size.height / 2f)
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                0.0f to Color.White.copy(alpha = 0.055f),
                                0.40f to Color.Transparent,
                                1.0f to Color.Transparent
                            ),
                            cornerRadius = r
                        )
                        drawContent()
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                0.0f to Color.White.copy(alpha = 0.19f),
                                0.45f to palette.borderHighlight.copy(alpha = 0.70f),
                                1.0f to palette.border.copy(alpha = 0.88f)
                            ),
                            cornerRadius = r,
                            style = Stroke(width = strokeW)
                        )
                    }
                }
            else -> Modifier
                .shadow(
                    elevation = 12.dp,
                    shape = pillShape,
                    ambientColor = Color.Black.copy(alpha = 0.72f),
                    spotColor = Color.Black.copy(alpha = 0.85f)
                )
                .clip(pillShape)
                .background(palette.pillGlassFill, pillShape)
                .drawWithCache {
                    val strokeW = 0.9.dp.toPx()
                    onDrawWithContent {
                        drawContent()
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                0.0f to palette.primary.copy(alpha = 0.44f),
                                0.38f to palette.borderHighlight.copy(alpha = 0.58f),
                                1.0f to palette.border.copy(alpha = 0.78f)
                            ),
                            cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
                            style = Stroke(width = strokeW)
                        )
                    }
                }
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                if (palette.isNothingDot) {
                    Brush.verticalGradient(
                        0.0f to Color.Transparent,
                        0.48f to palette.background.copy(alpha = 0.20f),
                        0.82f to palette.background.copy(alpha = 0.46f),
                        1.0f to palette.background.copy(alpha = 0.64f)
                    )
                } else {
                    Brush.verticalGradient(
                        0.0f to Color.Transparent,
                        0.35f to palette.background.copy(alpha = 0.68f),
                        0.78f to palette.background.copy(alpha = 0.92f),
                        1.0f to palette.background
                    )
                }
            )
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        val pull = magneticPull.value

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp),
            modifier = Modifier.testTag("split_floating_nav_container")
        ) {
            // 1. Compact 3-Tab Pill (Focus, Schedule, Stats) — Icon-Above-Label stacked ergonomics
            Box(
                modifier = Modifier
                    .widthIn(min = 216.dp, max = 244.dp)
                    .height(52.dp)
                    .graphicsLayer {
                        // Right end stretches & eases subtly rightward toward the Settings circle during transition
                        transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0.5f)
                        scaleX = 1f + pull * 0.022f
                        scaleY = 1f - pull * 0.014f
                        translationX = pull * 3.5.dp.toPx()
                    }
                    .then(surfaceBgModifier)
                    .pointerInput(tabCount) {
                        detectHorizontalDragGestures(
                            onDragStart = { offset ->
                                lastScrubbedIndex = if (currentIsSettings) -1 else currentSelected
                                val width = size.width.toFloat().coerceAtLeast(1f)
                                val idx = ((offset.x / width) * tabCount).toInt().coerceIn(0, tabCount - 1)
                                if (idx != lastScrubbedIndex) {
                                    lastScrubbedIndex = idx
                                    haptics.segment()
                                    currentOnSelect(idx)
                                }
                            },
                            onHorizontalDrag = { change, _ ->
                                change.consume()
                                val width = size.width.toFloat().coerceAtLeast(1f)
                                val idx = ((change.position.x / width) * tabCount).toInt().coerceIn(0, tabCount - 1)
                                if (idx != lastScrubbedIndex) {
                                    lastScrubbedIndex = idx
                                    haptics.segment()
                                    currentOnSelect(idx)
                                }
                            }
                        )
                    }
                    .padding(4.dp)
                    .testTag("main_nav_pill")
            ) {
                fun computePillSpan(): Pair<Float, Float> {
                    return if (isPagerDragged && !isSettingsSelected) {
                        computeLiveDragSpan(pagerPositionProvider())
                    } else {
                        val l = leftEdge.value.coerceIn(0f, maxIdx)
                        val r = rightEdge.value.coerceIn(l + 0.85f, tabCount.toFloat())
                        l to r
                    }
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    // Elastic morphing pill indicator drawn on GPU canvas (glides & fades smoothly when handing off to Settings)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .drawWithCache {
                                val liquidBrushColors = listOf(Color(0xFFF2F5FA), Color(0xFFCFD8E6))
                                val solarBrushColors = listOf(Color(0xFFFFBC38), Color(0xFFFF910A))
                                onDrawBehind {
                                    val pillAlpha = (1f - settingsProgress).coerceIn(0f, 1f)
                                    if (pillAlpha <= 0.01f) return@onDrawBehind

                                    val (spanL, spanR) = computePillSpan()
                                    val slotW = size.width / tabCount.toFloat()
                                    val stretchExcess = ((spanR - spanL) - 1f).coerceAtLeast(0f)
                                    val handoffShiftX = settingsProgress * 14.dp.toPx()
                                    val vInset = (size.height * (stretchExcess * 0.09f + settingsProgress * 0.14f))
                                        .coerceIn(0f, size.height * 0.24f)
                                    val pillX = spanL * slotW + handoffShiftX
                                    val rawW = ((spanR - spanL) * slotW * (1f - settingsProgress * 0.22f))
                                    val pillW = rawW.coerceAtLeast(1f)
                                    val pillH = (size.height - vInset * 2f).coerceAtLeast(1f)
                                    val corner = CornerRadius(pillH / 2f, pillH / 2f)

                                    when {
                                        palette.isLiquidGlass -> {
                                            drawRoundRect(
                                                brush = Brush.verticalGradient(
                                                    colors = liquidBrushColors,
                                                    startY = vInset,
                                                    endY = vInset + pillH
                                                ),
                                                topLeft = Offset(pillX, vInset),
                                                size = Size(pillW, pillH),
                                                cornerRadius = corner,
                                                alpha = pillAlpha
                                            )
                                            drawRoundRect(
                                                brush = Brush.verticalGradient(
                                                    0.0f to Color.White.copy(alpha = 0.85f),
                                                    0.5f to Color.White.copy(alpha = 0.22f),
                                                    1.0f to Color.White.copy(alpha = 0.42f),
                                                    startY = vInset,
                                                    endY = vInset + pillH
                                                ),
                                                topLeft = Offset(pillX, vInset),
                                                size = Size(pillW, pillH),
                                                cornerRadius = corner,
                                                style = Stroke(width = 0.85.dp.toPx()),
                                                alpha = pillAlpha
                                            )
                                        }
                                        palette.isSolarAmber -> {
                                            drawRoundRect(
                                                brush = Brush.verticalGradient(
                                                    colors = solarBrushColors,
                                                    startY = vInset,
                                                    endY = vInset + pillH
                                                ),
                                                topLeft = Offset(pillX, vInset),
                                                size = Size(pillW, pillH),
                                                cornerRadius = corner,
                                                alpha = pillAlpha
                                            )
                                        }
                                        else -> {
                                            drawRoundRect(
                                                brush = Brush.verticalGradient(
                                                    colors = listOf(
                                                        androidx.compose.ui.graphics.lerp(palette.primary, Color.White, 0.10f),
                                                        palette.primary
                                                    ),
                                                    startY = vInset,
                                                    endY = vInset + pillH
                                                ),
                                                topLeft = Offset(pillX, vInset),
                                                size = Size(pillW, pillH),
                                                cornerRadius = corner,
                                                alpha = pillAlpha
                                            )
                                            drawRoundRect(
                                                brush = Brush.verticalGradient(
                                                    0.0f to palette.primarySecondary.copy(alpha = 0.34f),
                                                    0.5f to Color.Transparent,
                                                    1.0f to Color.Black.copy(alpha = 0.18f),
                                                    startY = vInset,
                                                    endY = vInset + pillH
                                                ),
                                                topLeft = Offset(pillX, vInset),
                                                size = Size(pillW, pillH),
                                                cornerRadius = corner,
                                                style = Stroke(width = 0.85.dp.toPx()),
                                                alpha = pillAlpha
                                            )
                                        }
                                    }
                                }
                            }
                    )

                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        tabs.forEachIndexed { index, tab ->
                            val isActiveMainTab = !isSettingsSelected && selectedIndex == index
                            PillTabItem(
                                tab = tab,
                                index = index,
                                isSelected = isActiveMainTab,
                                spanProvider = { computePillSpan() },
                                indicatorShape = indicatorShape,
                                selectedColor = palette.onPrimary,
                                unselectedColor = if (palette.isLiquidGlass) Color(0xFFB4BCCB) else palette.textSecondary,
                                onClick = {
                                    if (!isActiveMainTab) {
                                        haptics.segment()
                                    }
                                    onSelectTab(index)
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )
                        }
                    }
                }
            }

            // 2. Detached Circular Icon-Only Settings Button — shifts leftward toward the pill during switch
            val settingsInteraction = remember { MutableInteractionSource() }
            val settingsPressScale = rememberSpringPressScale(settingsInteraction, pressedScale = 0.90f)
            val settingsIconTint by animateColorAsState(
                targetValue = when {
                    isSettingsSelected -> palette.onPrimary
                    palette.isLiquidGlass -> Color(0xFFB4BCCB)
                    else -> palette.textSecondary
                },
                animationSpec = spring(
                    dampingRatio = 0.85f,
                    stiffness = Spring.StiffnessMediumLow
                ),
                label = "settings_circle_icon_tint"
            )

            Box(
                modifier = Modifier
                    .size(52.dp)
                    .graphicsLayer {
                        // Settings circle glides leftward toward the main nav pill with subtle liquid stretch during switch
                        translationX = -pull * 6.dp.toPx()
                        scaleX = settingsPressScale * (1f + pull * 0.075f)
                        scaleY = settingsPressScale * (1f - pull * 0.045f)
                    }
                    .then(surfaceBgModifier)
                    .clickable(
                        interactionSource = settingsInteraction,
                        indication = null,
                        onClick = {
                            if (!isSettingsSelected) {
                                haptics.segment()
                            }
                            onSelectSettings()
                        }
                    )
                    .padding(4.dp)
                    .testTag("nav_settings"),
                contentAlignment = Alignment.Center
            ) {
                // Expanding active circle fill inside the detached Settings orb
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .drawWithCache {
                            val liquidBrushColors = listOf(Color(0xFFF2F5FA), Color(0xFFCFD8E6))
                            val solarBrushColors = listOf(Color(0xFFFFBC38), Color(0xFFFF910A))
                            onDrawBehind {
                                val alpha = settingsProgress.coerceIn(0f, 1f)
                                if (alpha <= 0.01f) return@onDrawBehind

                                val radius = (size.minDimension * 0.5f) * (0.68f + 0.32f * alpha)
                                // Starts slightly left (toward main pill) and glides smoothly to center
                                val cx = size.width * 0.5f - (1f - alpha) * 6.dp.toPx()
                                val cy = size.height * 0.5f
                                val center = Offset(cx, cy)

                                when {
                                    palette.isLiquidGlass -> {
                                        drawCircle(
                                            brush = Brush.verticalGradient(liquidBrushColors),
                                            radius = radius,
                                            center = center,
                                            alpha = alpha
                                        )
                                        drawCircle(
                                            brush = Brush.verticalGradient(
                                                0.0f to Color.White.copy(alpha = 0.85f),
                                                0.5f to Color.White.copy(alpha = 0.22f),
                                                1.0f to Color.White.copy(alpha = 0.42f)
                                            ),
                                            radius = radius,
                                            center = center,
                                            style = Stroke(width = 0.85.dp.toPx()),
                                            alpha = alpha
                                        )
                                    }
                                    palette.isSolarAmber -> {
                                        drawCircle(
                                            brush = Brush.verticalGradient(solarBrushColors),
                                            radius = radius,
                                            center = center,
                                            alpha = alpha
                                        )
                                    }
                                    else -> {
                                        drawCircle(
                                            brush = Brush.verticalGradient(
                                                colors = listOf(
                                                    androidx.compose.ui.graphics.lerp(palette.primary, Color.White, 0.10f),
                                                    palette.primary
                                                )
                                            ),
                                            radius = radius,
                                            center = center,
                                            alpha = alpha
                                        )
                                        drawCircle(
                                            brush = Brush.verticalGradient(
                                                0.0f to palette.primarySecondary.copy(alpha = 0.34f),
                                                0.5f to Color.Transparent,
                                                1.0f to Color.Black.copy(alpha = 0.18f)
                                            ),
                                            radius = radius,
                                            center = center,
                                            style = Stroke(width = 0.85.dp.toPx()),
                                            alpha = alpha
                                        )
                                    }
                                }
                            }
                        }
                )

                AnimatedSettingsGearIcon(
                    isSelected = isSettingsSelected,
                    tint = settingsIconTint,
                    rotationDeg = settingsGearRotation,
                    modifier = Modifier
                        .size(19.dp)
                        .graphicsLayer {
                            translationX = -pull * 1.5.dp.toPx()
                        }
                )
            }
        }
    }
}

@Composable
private fun PillTabItem(
    tab: PillNavTab,
    index: Int,
    isSelected: Boolean,
    spanProvider: () -> Pair<Float, Float>,
    indicatorShape: RoundedCornerShape,
    selectedColor: Color,
    unselectedColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressScale = rememberSpringPressScale(interactionSource, pressedScale = 0.92f)
    var clickPulseCount by remember { mutableIntStateOf(0) }
    val contentColor by animateColorAsState(
        targetValue = if (isSelected) selectedColor else unselectedColor,
        animationSpec = spring(
            dampingRatio = 0.85f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "pill_tab_color"
    )

    Column(
        modifier = modifier
            .clip(indicatorShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    clickPulseCount++
                    onClick()
                }
            )
            .graphicsLayer {
                val (spanL, spanR) = spanProvider()
                val pillCenter = (spanL + spanR) * 0.5f
                val slotCenter = index + 0.5f
                val stretch = ((spanR - spanL) - 1f).coerceIn(0f, 1.4f)
                val delta = pillCenter - slotCenter
                val proximity = (1f - kotlin.math.abs(delta) * 0.85f).coerceIn(0f, 1f)
                val dir = when {
                    delta > 0.02f -> 1f
                    delta < -0.02f -> -1f
                    else -> 0f
                }
                translationX = dir * stretch * proximity * 6.dp.toPx()
                val bounceScale = pressScale * (1f + if (isSelected) stretch * 0.045f else -stretch * proximity * 0.02f)
                scaleX = bounceScale
                scaleY = bounceScale
            }
            .testTag(tab.testTag),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AnimatedNavTabIcon(
            kind = tab.iconKind,
            isSelected = isSelected,
            clickPulseCount = clickPulseCount,
            tint = contentColor,
            modifier = Modifier.size(17.dp)
        )
        Box(modifier = Modifier.height(2.dp))
        Text(
            text = tab.label,
            style = MaterialTheme.typography.labelMedium,
            fontSize = 9.5.sp,
            letterSpacing = 0.25.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            color = contentColor,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun AnimatedNavTabIcon(
    kind: FocusNavIconKind,
    isSelected: Boolean,
    clickPulseCount: Int,
    tint: Color,
    modifier: Modifier = Modifier
) {
    val activation = remember { Animatable(if (isSelected) 1f else 0f) }
    val pulse = remember { Animatable(0f) }

    LaunchedEffect(isSelected) {
        activation.animateTo(
            targetValue = if (isSelected) 1f else 0f,
            animationSpec = spring(dampingRatio = 0.68f, stiffness = 420f)
        )
    }

    LaunchedEffect(clickPulseCount, isSelected) {
        if (clickPulseCount > 0 || isSelected) {
            pulse.snapTo(0f)
            pulse.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.56f, stiffness = 360f)
            )
            pulse.animateTo(
                targetValue = 0f,
                animationSpec = spring(dampingRatio = 0.80f, stiffness = 320f)
            )
        }
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        val strokeW = (w * 0.10f).coerceAtLeast(1.6f)
        val act = activation.value
        val bounce = pulse.value

        when (kind) {
            FocusNavIconKind.FOCUS -> {
                // Clean architectural Focus Shield Lock with animating shackle & inner beacon
                val bodyW = w * 0.62f
                val bodyH = h * 0.46f
                val bodyLeft = cx - bodyW / 2f
                val bodyTop = cy - bodyH * 0.10f + bounce * h * 0.04f
                val corner = w * 0.15f
                // Shackle bounces slightly upward on click before snapping shut when active
                val shackleLift = (1f - act) * h * 0.06f + bounce * h * 0.09f
                val shackleW = bodyW * 0.56f
                val shackleTop = cy - h * 0.40f - shackleLift

                drawArc(
                    color = tint,
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(cx - shackleW / 2f, shackleTop),
                    size = Size(shackleW, shackleW * 1.15f),
                    style = Stroke(width = strokeW, cap = StrokeCap.Round)
                )
                if (act > 0.25f) {
                    drawRoundRect(
                        color = tint.copy(alpha = 0.22f * act),
                        topLeft = Offset(bodyLeft, bodyTop),
                        size = Size(bodyW, bodyH),
                        cornerRadius = CornerRadius(corner, corner)
                    )
                }
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(bodyLeft, bodyTop),
                    size = Size(bodyW, bodyH),
                    cornerRadius = CornerRadius(corner, corner),
                    style = Stroke(width = strokeW, join = StrokeJoin.Round)
                )
                // Inner keyhole beacon expands crisply on selection
                drawCircle(
                    color = tint,
                    radius = w * (0.075f + 0.025f * act + 0.03f * bounce),
                    center = Offset(cx, bodyTop + bodyH * 0.52f)
                )
            }

            FocusNavIconKind.SCHEDULE -> {
                // Precision Chrono Dial with sweeping minute hand on click
                val r = minOf(w, h) * 0.39f
                if (act > 0.2f) {
                    drawCircle(
                        color = tint.copy(alpha = 0.16f * act),
                        radius = r,
                        center = Offset(cx, cy)
                    )
                }
                drawCircle(
                    color = tint,
                    radius = r,
                    center = Offset(cx, cy),
                    style = Stroke(width = strokeW)
                )
                // Hour hand + animated minute hand
                val hourRad = (-135f) * (PI / 180.0)
                drawLine(
                    color = tint,
                    start = Offset(cx, cy),
                    end = Offset(cx + (r * 0.44f * cos(hourRad)).toFloat(), cy + (r * 0.44f * sin(hourRad)).toFloat()),
                    strokeWidth = strokeW,
                    cap = StrokeCap.Round
                )
                val minDeg = -90f + bounce * 180f + act * 30f
                val minRad = minDeg * (PI / 180.0)
                drawLine(
                    color = tint,
                    start = Offset(cx, cy),
                    end = Offset(cx + (r * 0.64f * cos(minRad)).toFloat(), cy + (r * 0.64f * sin(minRad)).toFloat()),
                    strokeWidth = strokeW * 0.92f,
                    cap = StrokeCap.Round
                )
                drawCircle(color = tint, radius = strokeW * 0.68f, center = Offset(cx, cy))
            }

            FocusNavIconKind.STATS -> {
                // 3-Bar Precision Telemetry Graph that animates upward in a stagger wave on click
                val barW = w * 0.165f
                val baseBottom = h * 0.84f
                val h1 = h * (0.34f + 0.10f * bounce)
                val h2 = h * (0.64f + 0.14f * bounce + 0.05f * act)
                val h3 = h * (0.46f + 0.12f * bounce)
                val xs = floatArrayOf(cx - w * 0.27f, cx, cx + w * 0.27f)
                val hs = floatArrayOf(h1, h2, h3)
                for (i in 0..2) {
                    val top = (baseBottom - hs[i]).coerceAtLeast(h * 0.10f)
                    val barRectH = (baseBottom - top).coerceAtLeast(barW)
                    if (act > 0.2f || i == 1) {
                        drawRoundRect(
                            color = tint.copy(alpha = if (i == 1 || act > 0.5f) 1f else 0.72f),
                            topLeft = Offset(xs[i] - barW / 2f, top),
                            size = Size(barW, barRectH),
                            cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                        )
                    } else {
                        drawRoundRect(
                            color = tint,
                            topLeft = Offset(xs[i] - barW / 2f, top),
                            size = Size(barW, barRectH),
                            cornerRadius = CornerRadius(barW / 2f, barW / 2f),
                            style = Stroke(width = strokeW * 0.85f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AnimatedSettingsGearIcon(
    isSelected: Boolean,
    tint: Color,
    rotationDeg: Float,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier.graphicsLayer {
            rotationZ = rotationDeg
        }
    ) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        val strokeW = (w * 0.095f).coerceAtLeast(1.6f)
        val innerR = minOf(w, h) * 0.155f
        val midR = minOf(w, h) * 0.30f
        val outerR = minOf(w, h) * 0.42f

        if (isSelected) {
            drawCircle(
                color = tint.copy(alpha = 0.20f),
                radius = midR,
                center = Offset(cx, cy)
            )
        }
        drawCircle(
            color = tint,
            radius = midR,
            center = Offset(cx, cy),
            style = Stroke(width = strokeW)
        )
        drawCircle(
            color = tint,
            radius = innerR,
            center = Offset(cx, cy),
            style = Stroke(width = strokeW * 0.85f)
        )
        for (i in 0 until 6) {
            val rad = (i * 60.0) * PI / 180.0
            drawLine(
                color = tint,
                start = Offset(cx + (midR * cos(rad)).toFloat(), cy + (midR * sin(rad)).toFloat()),
                end = Offset(cx + (outerR * cos(rad)).toFloat(), cy + (outerR * sin(rad)).toFloat()),
                strokeWidth = strokeW * 1.15f,
                cap = StrokeCap.Round
            )
        }
    }
}
