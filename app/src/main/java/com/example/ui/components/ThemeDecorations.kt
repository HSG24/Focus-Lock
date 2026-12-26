package com.example.ui.components

import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AppVisualTheme
import com.example.ui.theme.FocusThemePalette
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalAnimationsEnabled
import com.example.ui.theme.LocalFocusTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Pure, single-purpose expressive ambient illumination canvas tailored to each theme.
 *
 * Intentionally renders ONLY smooth atmospheric light gradients on the dark void—never lines,
 * arcs, grids, or beacons—so it pairs cleanly with [ThemeScenicBackdropOverlay] with zero
 * visual or conceptual collisions.
 */
@Composable
fun ThemeBackdropLayer(
    modifier: Modifier = Modifier,
    palette: FocusThemePalette = LocalFocusTheme.current,
    showBottomDecorations: Boolean = true,
    scrollOffsetProvider: () -> Float = { 0f }
) {
    val animationsEnabled = LocalAnimationsEnabled.current

    when (palette.theme) {
        AppVisualTheme.LIQUID_GLASS -> {
            val driftPhase = if (animationsEnabled) {
                val transition = rememberInfiniteTransition(label = "theme_backdrop_ambient")
                val anim by transition.animateFloat(
                    initialValue = 0f,
                    targetValue = 1f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 10500, easing = EaseInOutSine),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "glass_caustic_drift"
                )
                anim
            } else {
                0.5f
            }

            Canvas(modifier = modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                drawRect(color = palette.background)

                val scrollOffsetPx = scrollOffsetProvider().coerceAtLeast(0f)
                val shiftX = (driftPhase - 0.5f) * w * 0.06f
                val shiftY = (driftPhase - 0.5f) * h * 0.03f

                // Restrained cool silver studio overhead key light (scrolls with page)
                val upperCenter = Offset(w * 0.38f + shiftX, h * 0.10f + shiftY - scrollOffsetPx)
                val upperRadius = (maxOf(w, h) * 0.58f).coerceAtLeast(1f)
                if (upperCenter.y + upperRadius > 0f) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0x1EE8EEF8),
                                Color(0x09606875),
                                Color.Transparent
                            ),
                            center = upperCenter,
                            radius = upperRadius
                        ),
                        radius = upperRadius,
                        center = upperCenter
                    )
                }

                // Quiet lower obsidian reflection bounce
                if (showBottomDecorations) {
                    val lowerCenter = Offset(w * 0.5f - shiftX * 0.5f, h * 0.96f)
                    val lowerRadius = (maxOf(w, h) * 0.46f).coerceAtLeast(1f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0x18DCE4F2),
                                Color(0x06303642),
                                Color.Transparent
                            ),
                            center = lowerCenter,
                            radius = lowerRadius
                        ),
                        radius = lowerRadius,
                        center = lowerCenter
                    )
                }
            }
        }

        AppVisualTheme.NOTHING_DOT -> {
            val dotBreath = if (animationsEnabled) {
                val transition = rememberInfiniteTransition(label = "dot_ambient_transition")
                val anim by transition.animateFloat(
                    initialValue = 0f,
                    targetValue = 1f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 8200, easing = EaseInOutSine),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "dot_ambient_breath"
                )
                anim
            } else {
                0.5f
            }

            Canvas(modifier = modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                drawRect(color = palette.background)

                val scrollOffsetPx = scrollOffsetProvider().coerceAtLeast(0f)

                // Whisper-subtle dark obsidian halo behind the center hero dial (zero loud red wash)
                val midCenter = Offset(w * 0.5f, h * 0.42f - scrollOffsetPx * 0.2f)
                val midRadius = (maxOf(w, h) * 0.44f).coerceAtLeast(1f)
                drawCircle(
                    brush = Brush.radialGradient(
                        0.0f to Color(0xFF1C1C22).copy(alpha = 0.24f),
                        0.52f to Color(0xFF0E0E12).copy(alpha = 0.12f),
                        1.0f to Color.Transparent,
                        center = midCenter,
                        radius = midRadius
                    ),
                    radius = midRadius,
                    center = midCenter
                )

                // Very dim, minimal lower ambient glow echoing the subtle bottom dots
                if (showBottomDecorations) {
                    val horizonCenter = Offset(w * 0.5f, h * 1.02f)
                    val horizonRadius = (maxOf(w, h) * 0.44f).coerceAtLeast(1f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            0.0f to palette.primary.copy(alpha = 0.085f + dotBreath * 0.015f),
                            0.45f to Color(0xFF290609).copy(alpha = 0.04f),
                            1.0f to Color.Transparent,
                            center = horizonCenter,
                            radius = horizonRadius
                        ),
                        radius = horizonRadius,
                        center = horizonCenter
                    )
                }
            }
        }

        AppVisualTheme.SOLAR_AMBER -> {
            val solarBreath = if (animationsEnabled) {
                val transition = rememberInfiniteTransition(label = "solar_ambient_transition")
                val anim by transition.animateFloat(
                    initialValue = 0f,
                    targetValue = 1f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 7200, easing = EaseInOutSine),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "solar_horizon_breath"
                )
                anim
            } else {
                0.5f
            }

            Canvas(modifier = modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                drawRect(color = palette.background)

                val scrollOffsetPx = scrollOffsetProvider().coerceAtLeast(0f)

                // Expressive warm dusk solar bloom crowning upper atmosphere (scrolls with page)
                val upperCenter = Offset(w * 0.5f, h * 0.14f - scrollOffsetPx)
                val upperRadius = (maxOf(w, h) * 0.62f).coerceAtLeast(1f)
                if (upperCenter.y + upperRadius > 0f) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                palette.primary.copy(alpha = 0.145f + solarBreath * 0.04f),
                                palette.primaryDeep.copy(alpha = 0.055f),
                                Color.Transparent
                            ),
                            center = upperCenter,
                            radius = upperRadius
                        ),
                        radius = upperRadius,
                        center = upperCenter
                    )
                }

                // Soft warm ambient warmth along lower horizon
                if (showBottomDecorations) {
                    val lowerCenter = Offset(w * 0.5f, h * 0.96f)
                    val lowerRadius = (maxOf(w, h) * 0.44f).coerceAtLeast(1f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                palette.primary.copy(alpha = 0.115f + solarBreath * 0.03f),
                                palette.primaryDeep.copy(alpha = 0.035f),
                                Color.Transparent
                            ),
                            center = lowerCenter,
                            radius = lowerRadius
                        ),
                        radius = lowerRadius,
                        center = lowerCenter
                    )
                }
            }
        }
    }
}

/**
 * Bespoke theme-crafted horizontal divider:
 * - **Liquid Glass**: Fading pearl specular light beam with tiny center refraction droplet.
 * - **Nothing Dot**: Precision uniform dotted technical rule anchored by a surgical Nothing Red center micro-dot.
 * - **Solar Amber**: Fine warm hairline centered on a crisp golden diamond ornament (`── ◇ ──`).
 */
@Composable
fun ThemedDivider(
    modifier: Modifier = Modifier,
    palette: FocusThemePalette = LocalFocusTheme.current
) {
    when {
        palette.isNothingDot -> {
            Box(
                modifier = modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .drawWithCache {
                        val dotRadius = 0.85.dp.toPx()
                        val spacing = 6.2.dp.toPx()
                        val y = size.height / 2f
                        val cx = size.width / 2f
                        val redDotRadius = 1.55.dp.toPx()
                        val centerGap = 7.dp.toPx()
                        onDrawBehind {
                            // Surgical centered Nothing Red calibration dot
                            drawCircle(
                                color = palette.primary.copy(alpha = 0.92f),
                                radius = redDotRadius,
                                center = Offset(cx, y)
                            )
                            // Symmetric uniform micro-dots tapering gracefully toward both edges
                            var offset = centerGap
                            val maxSpan = (size.width / 2f - dotRadius).coerceAtLeast(1f)
                            while (offset < maxSpan) {
                                val edgeFade = (1f - (offset / maxSpan) * 0.72f).coerceIn(0.18f, 1f)
                                val c = palette.borderHighlight.copy(alpha = 0.65f * edgeFade)
                                drawCircle(color = c, radius = dotRadius, center = Offset(cx - offset, y))
                                drawCircle(color = c, radius = dotRadius, center = Offset(cx + offset, y))
                                offset += spacing
                            }
                        }
                    }
            )
        }

        palette.isLiquidGlass -> {
            Box(
                modifier = modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .drawWithCache {
                        val y = size.height / 2f
                        val lineH = 0.75.dp.toPx()
                        val brush = Brush.horizontalGradient(
                            0f to Color.Transparent,
                            0.2f to Color.White.copy(alpha = 0.13f),
                            0.5f to Color.White.copy(alpha = 0.26f),
                            0.8f to Color.White.copy(alpha = 0.13f),
                            1f to Color.Transparent
                        )
                        onDrawBehind {
                            drawRect(
                                brush = brush,
                                topLeft = Offset(0f, y - lineH / 2f),
                                size = Size(size.width, lineH)
                            )
                            drawCircle(
                                color = Color.White.copy(alpha = 0.34f),
                                radius = 1.3.dp.toPx(),
                                center = Offset(size.width / 2f, y)
                            )
                        }
                    }
            )
        }

        else -> {
            Box(
                modifier = modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .drawWithCache {
                        val y = size.height / 2f
                        val cx = size.width / 2f
                        val diamondR = 2.5.dp.toPx()
                        val gap = diamondR + 5.dp.toPx()
                        val stroke = 0.75.dp.toPx()
                        val leftBrush = Brush.horizontalGradient(
                            0f to Color.Transparent,
                            1f to palette.primary.copy(alpha = 0.32f),
                            startX = 0f,
                            endX = (cx - gap).coerceAtLeast(1f)
                        )
                        val rightBrush = Brush.horizontalGradient(
                            0f to palette.primary.copy(alpha = 0.32f),
                            1f to Color.Transparent,
                            startX = (cx + gap).coerceAtLeast(1f),
                            endX = size.width.coerceAtLeast(cx + gap + 1f)
                        )
                        val diamondPath = Path().apply {
                            moveTo(cx, y - diamondR)
                            lineTo(cx + diamondR, y)
                            lineTo(cx, y + diamondR)
                            lineTo(cx - diamondR, y)
                            close()
                        }
                        onDrawBehind {
                            if (cx - gap > 0f) {
                                drawLine(
                                    brush = leftBrush,
                                    start = Offset(0f, y),
                                    end = Offset(cx - gap, y),
                                    strokeWidth = stroke
                                )
                            }
                            if (cx + gap < size.width) {
                                drawLine(
                                    brush = rightBrush,
                                    start = Offset(cx + gap, y),
                                    end = Offset(size.width, y),
                                    strokeWidth = stroke
                                )
                            }
                            drawPath(
                                path = diamondPath,
                                color = palette.primary.copy(alpha = 0.60f),
                                style = Stroke(width = 0.85.dp.toPx())
                            )
                        }
                    }
            )
        }
    }
}

/**
 * Theme-specific micro-ornamented section header for Settings, Schedule, Stats, and Backup screens.
 */
@Composable
fun ThemedSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    palette: FocusThemePalette = LocalFocusTheme.current,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Canvas(modifier = Modifier.size(10.dp)) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                when (palette.theme) {
                    AppVisualTheme.LIQUID_GLASS -> {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color.White.copy(alpha = 0.68f), Color.Transparent),
                                center = Offset(cx, cy),
                                radius = size.minDimension * 0.5f
                            ),
                            radius = size.minDimension * 0.5f,
                            center = Offset(cx, cy)
                        )
                        drawCircle(
                            color = palette.primary,
                            radius = 2.dp.toPx(),
                            center = Offset(cx, cy)
                        )
                    }
                    AppVisualTheme.NOTHING_DOT -> {
                        drawCircle(
                            color = palette.primary.copy(alpha = 0.24f),
                            radius = 4.4.dp.toPx(),
                            center = Offset(cx, cy)
                        )
                        drawCircle(
                            color = palette.primary,
                            radius = 2.1.dp.toPx(),
                            center = Offset(cx, cy)
                        )
                    }
                    AppVisualTheme.SOLAR_AMBER -> {
                        val r = 3.4.dp.toPx()
                        val path = Path().apply {
                            moveTo(cx, cy - r)
                            lineTo(cx + r, cy)
                            lineTo(cx, cy + r)
                            lineTo(cx - r, cy)
                            close()
                        }
                        drawPath(path = path, color = palette.primary)
                    }
                }
            }

            Text(
                text = title.uppercase(),
                fontFamily = if (palette.isNothingDot) palette.displayFont else if (palette.isSolarAmber) palette.displayFont else JetBrainsMono,
                fontSize = if (palette.isNothingDot) 12.sp else 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = if (palette.isNothingDot) 1.8.sp else 1.5.sp,
                color = palette.textSecondary
            )
        }
        if (trailing != null) {
            trailing()
        }
    }
}

/**
 * Delicate sculpted outer orbital frame wrapping the central hero timer dial.
 */
@Composable
fun ThemedHeroOrbitFrame(
    modifier: Modifier = Modifier,
    palette: FocusThemePalette = LocalFocusTheme.current,
    content: @Composable BoxScope.() -> Unit
) {
    val animationsEnabled = LocalAnimationsEnabled.current
    val slowPhase = if (animationsEnabled) {
        val transition = rememberInfiniteTransition(label = "hero_orbit_ambient")
        val anim by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 6800, easing = EaseInOutSine),
                repeatMode = RepeatMode.Reverse
            ),
            label = "hero_orbit_phase"
        )
        anim
    } else {
        0.5f
    }

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val outerR = (minOf(size.width, size.height) / 2f) - 2.dp.toPx()

            when (palette.theme) {
                AppVisualTheme.LIQUID_GLASS -> {
                    // Blown obsidian liquid-glass orbit ring with diagonal studio glints
                    drawCircle(
                        brush = Brush.linearGradient(
                            0.00f to Color.White.copy(alpha = 0.28f + slowPhase * 0.06f),
                            0.28f to Color.White.copy(alpha = 0.05f),
                            0.55f to Color.White.copy(alpha = 0.02f),
                            0.82f to Color.White.copy(alpha = 0.06f),
                            1.00f to Color.White.copy(alpha = 0.20f + slowPhase * 0.05f),
                            start = Offset(cx - outerR, cy - outerR),
                            end = Offset(cx + outerR, cy + outerR)
                        ),
                        radius = outerR,
                        center = Offset(cx, cy),
                        style = Stroke(width = 0.85.dp.toPx())
                    )
                    val moteAngles = floatArrayOf(-135f, 45f)
                    moteAngles.forEachIndexed { idx, deg ->
                        val rad = Math.toRadians(deg + (if (idx == 0) slowPhase * 5f else -slowPhase * 5f).toDouble())
                        val mx = cx + (outerR * cos(rad)).toFloat()
                        val my = cy + (outerR * sin(rad)).toFloat()
                        drawCircle(
                            color = Color.White.copy(alpha = 0.18f + slowPhase * 0.10f),
                            radius = 3.2.dp.toPx(),
                            center = Offset(mx, my)
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = 0.88f),
                            radius = 1.2.dp.toPx(),
                            center = Offset(mx, my)
                        )
                    }
                }

                AppVisualTheme.NOTHING_DOT -> {
                    // Minimal Nothing Phone Glyph symmetrical outer light bars + quiet zenith tick
                    val arcRectTopLeft = Offset(cx - outerR, cy - outerR)
                    val arcRectSize = Size(outerR * 2f, outerR * 2f)
                    val glyphWhite = Color.White.copy(alpha = 0.22f + slowPhase * 0.08f)
                    val glyphHalo = Color.White.copy(alpha = 0.04f + slowPhase * 0.02f)

                    // Left & Right Glyph light arc rails
                    for (startDeg in floatArrayOf(-34f, 146f)) {
                        drawArc(
                            color = glyphHalo,
                            startAngle = startDeg,
                            sweepAngle = 68f,
                            useCenter = false,
                            topLeft = arcRectTopLeft,
                            size = arcRectSize,
                            style = Stroke(width = 4.5.dp.toPx(), cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = glyphWhite,
                            startAngle = startDeg,
                            sweepAngle = 68f,
                            useCenter = false,
                            topLeft = arcRectTopLeft,
                            size = arcRectSize,
                            style = Stroke(width = 1.2.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }

                    // Razor-clean zenith (12-o'clock) calibration tick — avoids colliding with ring's lead dot
                    drawLine(
                        color = Color.White.copy(alpha = 0.26f),
                        start = Offset(cx, cy - outerR - 1.dp.toPx()),
                        end = Offset(cx, cy - outerR + 3.dp.toPx()),
                        strokeWidth = 1.05.dp.toPx(),
                        cap = StrokeCap.Round
                    )

                    // Bottom matching delicate calibration tick
                    drawLine(
                        color = Color.White.copy(alpha = 0.22f),
                        start = Offset(cx, cy + outerR - 3.dp.toPx()),
                        end = Offset(cx, cy + outerR + 1.dp.toPx()),
                        strokeWidth = 1.05.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }

                AppVisualTheme.SOLAR_AMBER -> {
                    // Precision chronograph outer bezel brackets & 4 cardinal diamond markers
                    val bracketR = outerR
                    val bracketStroke = Stroke(width = 0.95.dp.toPx(), cap = StrokeCap.Round)
                    val starts = floatArrayOf(-26f, 64f, 154f, 244f)
                    starts.forEach { start ->
                        drawArc(
                            color = palette.primary.copy(alpha = 0.24f + slowPhase * 0.09f),
                            startAngle = start,
                            sweepAngle = 52f,
                            useCenter = false,
                            topLeft = Offset(cx - bracketR, cy - bracketR),
                            size = Size(bracketR * 2f, bracketR * 2f),
                            style = bracketStroke
                        )
                    }
                    for (i in 0 until 4) {
                        val rad = Math.toRadians(-90.0 + i * 90.0)
                        val px = cx + (bracketR * cos(rad)).toFloat()
                        val py = cy + (bracketR * sin(rad)).toFloat()
                        val r = 2.4.dp.toPx()
                        val diamond = Path().apply {
                            moveTo(px, py - r)
                            lineTo(px + r, py)
                            lineTo(px, py + r)
                            lineTo(px - r, py)
                            close()
                        }
                        drawPath(
                            path = diamond,
                            color = palette.primary.copy(alpha = 0.58f + slowPhase * 0.20f)
                        )
                    }
                }
            }
        }
        content()
    }
}

/**
 * Bespoke sculpted timer ring for each of the 3 visual themes with gentle ambient motion.
 */
@Composable
fun ThemedTimerRing(
    progress: Float,
    modifier: Modifier = Modifier,
    size: Dp = 188.dp,
    palette: FocusThemePalette = LocalFocusTheme.current,
    content: @Composable BoxScope.() -> Unit
) {
    val animationsEnabled = LocalAnimationsEnabled.current
    val ambientPulse = if (animationsEnabled) {
        val transition = rememberInfiniteTransition(label = "timer_ring_ambient")
        val anim by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3200, easing = EaseInOutSine),
                repeatMode = RepeatMode.Reverse
            ),
            label = "timer_ring_pulse"
        )
        anim
    } else {
        0.5f
    }

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val clamped = progress.coerceIn(0f, 1f)
            val cx = this.size.width / 2f
            val cy = this.size.height / 2f
            val radius = (minOf(this.size.width, this.size.height) / 2f) - 10.dp.toPx()

            when (palette.theme) {
                AppVisualTheme.NOTHING_DOT -> {
                    val totalDots = 48
                    val activeDots = (totalDots * clamped).toInt()
                        .let { if (clamped > 0f && it == 0) 1 else it }
                    val innerDialR = radius - 10.dp.toPx()

                    // Recessed machined graphite hardware dial interior with crisp stepped bevel
                    drawCircle(
                        brush = Brush.verticalGradient(
                            0.0f to palette.surfaceElevated.copy(alpha = 0.92f),
                            0.55f to palette.surface.copy(alpha = 0.94f),
                            1.0f to palette.background.copy(alpha = 0.96f),
                            startY = cy - innerDialR,
                            endY = cy + innerDialR
                        ),
                        radius = innerDialR,
                        center = Offset(cx, cy)
                    )
                    // Subtle overhead soft sheen inside dial
                    drawCircle(
                        brush = Brush.radialGradient(
                            0.0f to palette.primarySecondary.copy(alpha = 0.055f),
                            0.62f to Color.Transparent,
                            center = Offset(cx, cy - innerDialR * 0.45f),
                            radius = innerDialR * 0.88f
                        ),
                        radius = innerDialR,
                        center = Offset(cx, cy)
                    )
                    // Crisp machined bevel rim
                    drawCircle(
                        brush = Brush.verticalGradient(
                            0.0f to palette.primarySecondary.copy(alpha = 0.24f),
                            0.50f to palette.borderHighlight.copy(alpha = 0.78f),
                            1.0f to palette.border.copy(alpha = 0.92f),
                            startY = cy - innerDialR,
                            endY = cy + innerDialR
                        ),
                        radius = innerDialR,
                        center = Offset(cx, cy),
                        style = Stroke(width = 0.95.dp.toPx())
                    )

                    // 4 razor-crisp cardinal index hairlines inside the recessed dial
                    for (j in 0 until 4) {
                        val rad = Math.toRadians(-90.0 + 90.0 * j)
                        val tOuter = innerDialR - 2.dp.toPx()
                        val tInner = innerDialR - 6.5.dp.toPx()
                        drawLine(
                            color = palette.textPrimary.copy(alpha = if (j == 0) 0.50f else 0.34f),
                            start = Offset(cx + (tInner * cos(rad)).toFloat(), cy + (tInner * sin(rad)).toFloat()),
                            end = Offset(cx + (tOuter * cos(rad)).toFloat(), cy + (tOuter * sin(rad)).toFloat()),
                            strokeWidth = 1.05.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }

                    // Outer 48-LED Precision Nothing dot-matrix ring
                    for (i in 0 until totalDots) {
                        val angleRad = Math.toRadians(-90.0 + (360.0 / totalDots) * i)
                        val dx = cx + (radius * cos(angleRad)).toFloat()
                        val dy = cy + (radius * sin(angleRad)).toFloat()
                        val isActive = i < activeDots
                        val isLeadDot = isActive && i == activeDots - 1

                        if (isActive) {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    0.0f to palette.primary.copy(
                                        alpha = if (isLeadDot) 0.48f + ambientPulse * 0.20f else 0.20f
                                    ),
                                    0.5f to palette.primary.copy(
                                        alpha = if (isLeadDot) 0.16f else 0.06f
                                    ),
                                    1.0f to Color.Transparent,
                                    center = Offset(dx, dy),
                                    radius = if (isLeadDot) 9.5.dp.toPx() else 5.2.dp.toPx()
                                ),
                                radius = if (isLeadDot) 9.5.dp.toPx() else 5.2.dp.toPx(),
                                center = Offset(dx, dy)
                            )
                        }
                        drawCircle(
                            color = when {
                                isLeadDot -> Color(0xFFFF5E66)
                                isActive -> palette.primarySecondary
                                i % 12 == 0 -> palette.textPrimary.copy(alpha = 0.58f)
                                i % 4 == 0 -> palette.borderHighlight.copy(alpha = 0.88f)
                                else -> palette.borderHighlight.copy(alpha = 0.66f)
                            },
                            radius = when {
                                isLeadDot -> (3.0f + ambientPulse * 0.42f).dp.toPx()
                                isActive -> 2.4.dp.toPx()
                                i % 12 == 0 -> 1.75.dp.toPx()
                                else -> 1.3.dp.toPx()
                            },
                            center = Offset(dx, dy)
                        )
                        if (isLeadDot) {
                            drawCircle(
                                color = Color(0xFFFFC5C8).copy(alpha = 0.88f),
                                radius = 1.05.dp.toPx(),
                                center = Offset(dx, dy)
                            )
                        }
                    }
                }

                AppVisualTheme.LIQUID_GLASS -> {
                    // Optical Obsidian Liquid Glass Lens Orb
                    val innerLensRadius = radius - 6.dp.toPx()
                    val sheenOffsetY = (ambientPulse - 0.5f) * innerLensRadius * 0.10f
                    val tl = Offset(cx - innerLensRadius, cy - innerLensRadius)
                    val br = Offset(cx + innerLensRadius, cy + innerLensRadius)

                    // 1. Deep crystal-black obsidian body (near-zero milky frost)
                    drawCircle(
                        brush = Brush.verticalGradient(
                            0.00f to Color(0xE80C0F16),
                            0.38f to Color(0xF005070B),
                            1.00f to Color(0xF5020305),
                            startY = tl.y,
                            endY = br.y
                        ),
                        radius = innerLensRadius,
                        center = Offset(cx, cy)
                    )

                    // 2. Tight top-left curved meniscus reflection highlight
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.11f + ambientPulse * 0.025f),
                                Color.White.copy(alpha = 0.02f),
                                Color.Transparent
                            ),
                            center = Offset(cx - innerLensRadius * 0.28f, cy - innerLensRadius * 0.44f + sheenOffsetY),
                            radius = innerLensRadius * 0.62f
                        ),
                        radius = innerLensRadius,
                        center = Offset(cx, cy)
                    )

                    // 3. Soft inner caustic bevel for true blown-glass depth
                    drawCircle(
                        brush = Brush.linearGradient(
                            0.00f to Color.White.copy(alpha = 0.16f),
                            0.24f to Color.White.copy(alpha = 0.03f),
                            0.55f to Color.Transparent,
                            0.80f to Color.White.copy(alpha = 0.03f),
                            1.00f to Color.White.copy(alpha = 0.11f),
                            start = tl,
                            end = br
                        ),
                        radius = innerLensRadius - 1.5.dp.toPx(),
                        center = Offset(cx, cy),
                        style = Stroke(width = 3.dp.toPx())
                    )

                    // 4. Razor-sharp diagonal specular studio rim around lens
                    drawCircle(
                        brush = Brush.linearGradient(
                            0.00f to Color.White.copy(alpha = 0.78f),
                            0.20f to Color.White.copy(alpha = 0.24f),
                            0.46f to Color.White.copy(alpha = 0.07f),
                            0.64f to Color.White.copy(alpha = 0.07f),
                            0.84f to Color.White.copy(alpha = 0.18f),
                            1.00f to Color.White.copy(alpha = 0.46f),
                            start = tl,
                            end = br
                        ),
                        radius = innerLensRadius,
                        center = Offset(cx, cy),
                        style = Stroke(width = 1.dp.toPx())
                    )

                    // 5. Recessed hairline progress track
                    val strokeW = 3.6.dp.toPx()
                    drawCircle(
                        color = Color.White.copy(alpha = 0.09f),
                        radius = radius,
                        center = Offset(cx, cy),
                        style = Stroke(width = strokeW)
                    )

                    // 6. Crisp liquid platinum/silver progress arc
                    if (clamped > 0f) {
                        drawArc(
                            brush = Brush.sweepGradient(
                                0.0f to Color(0xFF5D6472),
                                0.45f to Color(0xFFFFFFFF),
                                0.85f to Color(0xFFC8D0DE),
                                1.0f to Color(0xFF5D6472)
                            ),
                            startAngle = -90f,
                            sweepAngle = 360f * clamped,
                            useCenter = false,
                            topLeft = Offset(cx - radius, cy - radius),
                            size = Size(radius * 2f, radius * 2f),
                            style = Stroke(width = strokeW, cap = StrokeCap.Round)
                        )

                        val tipRad = Math.toRadians(-90.0 + 360.0 * clamped)
                        val tipX = cx + (radius * cos(tipRad)).toFloat()
                        val tipY = cy + (radius * sin(tipRad)).toFloat()
                        drawCircle(
                            color = Color.White.copy(alpha = 0.26f + ambientPulse * 0.14f),
                            radius = (6.0f + ambientPulse * 1.4f).dp.toPx(),
                            center = Offset(tipX, tipY)
                        )
                        drawCircle(
                            color = Color.White,
                            radius = 2.6.dp.toPx(),
                            center = Offset(tipX, tipY)
                        )
                    }
                }

                AppVisualTheme.SOLAR_AMBER -> {
                    val innerBezelR = radius - 9.dp.toPx()

                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFF1D180F).copy(alpha = 0.55f),
                                Color(0xFF0A0906).copy(alpha = 0.35f)
                            ),
                            center = Offset(cx, cy),
                            radius = innerBezelR
                        ),
                        radius = innerBezelR,
                        center = Offset(cx, cy)
                    )

                    drawCircle(
                        color = palette.primary.copy(alpha = 0.16f),
                        radius = innerBezelR,
                        center = Offset(cx, cy),
                        style = Stroke(width = 0.8.dp.toPx())
                    )

                    val ticks = 60
                    val activeTicks = (ticks * clamped).toInt()
                    for (i in 0 until ticks) {
                        val rad = Math.toRadians(-90.0 + (360.0 / ticks) * i)
                        val isCardinal = i % 15 == 0
                        val isMajor = i % 5 == 0
                        val outer = radius + when {
                            isCardinal -> 4.5.dp.toPx()
                            isMajor -> 3.4.dp.toPx()
                            else -> 1.7.dp.toPx()
                        }
                        val inner = radius - when {
                            isCardinal -> 5.0.dp.toPx()
                            isMajor -> 3.8.dp.toPx()
                            else -> 1.7.dp.toPx()
                        }
                        val isActive = i < activeTicks
                        drawLine(
                            color = when {
                                isActive -> palette.primary
                                isCardinal -> palette.primary.copy(alpha = 0.42f)
                                else -> palette.borderHighlight.copy(alpha = 0.62f)
                            },
                            start = Offset(cx + (inner * cos(rad)).toFloat(), cy + (inner * sin(rad)).toFloat()),
                            end = Offset(cx + (outer * cos(rad)).toFloat(), cy + (outer * sin(rad)).toFloat()),
                            strokeWidth = when {
                                isCardinal -> 2.1.dp.toPx()
                                isMajor -> 1.6.dp.toPx()
                                else -> 0.85.dp.toPx()
                            },
                            cap = StrokeCap.Round
                        )
                    }

                    if (clamped > 0f) {
                        drawArc(
                            brush = Brush.sweepGradient(
                                0.0f to palette.primaryDeep,
                                0.5f to palette.primary,
                                1.0f to Color(0xFFFFD86B)
                            ),
                            startAngle = -90f,
                            sweepAngle = 360f * clamped,
                            useCenter = false,
                            topLeft = Offset(cx - innerBezelR, cy - innerBezelR),
                            size = Size(innerBezelR * 2f, innerBezelR * 2f),
                            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                        )
                        val tipRad = Math.toRadians(-90.0 + 360.0 * clamped)
                        val tipX = cx + (innerBezelR * cos(tipRad)).toFloat()
                        val tipY = cy + (innerBezelR * sin(tipRad)).toFloat()
                        drawCircle(
                            color = palette.primary.copy(alpha = 0.28f + ambientPulse * 0.16f),
                            radius = 5.5.dp.toPx(),
                            center = Offset(tipX, tipY)
                        )
                        drawCircle(
                            color = Color(0xFFFFE599),
                            radius = 2.2.dp.toPx(),
                            center = Offset(tipX, tipY)
                        )
                    }
                }
            }
        }
        content()
    }
}

/**
 * Multi-step / quiz progress indicator styled uniquely per theme.
 */
@Composable
fun ThemedProgressSegments(
    total: Int,
    completed: Int,
    modifier: Modifier = Modifier,
    activeIndex: Int = completed,
    palette: FocusThemePalette = LocalFocusTheme.current
) {
    val safeTotal = total.coerceAtLeast(1)
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(if (palette.isNothingDot) 6.dp else 5.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (i in 0 until safeTotal) {
            val isDone = i < completed
            val isCurrent = i == activeIndex && !isDone
            when (palette.theme) {
                AppVisualTheme.NOTHING_DOT -> {
                    Canvas(modifier = Modifier.size(if (isCurrent) 12.dp else 9.dp)) {
                        val c = Offset(size.width / 2f, size.height / 2f)
                        if (isDone || isCurrent) {
                            drawCircle(
                                color = palette.primary.copy(alpha = if (isCurrent) 0.38f else 0.24f),
                                radius = size.minDimension * 0.5f,
                                center = c
                            )
                        }
                        drawCircle(
                            color = when {
                                isDone -> palette.primary
                                isCurrent -> Color(0xFFFF5A62)
                                else -> palette.borderHighlight.copy(alpha = 0.72f)
                            },
                            radius = when {
                                isDone -> 3.0.dp.toPx()
                                isCurrent -> 3.5.dp.toPx()
                                else -> 2.1.dp.toPx()
                            },
                            center = c
                        )
                    }
                }

                AppVisualTheme.LIQUID_GLASS -> {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(4.dp)
                            .drawWithCache {
                                val corner = CornerRadius(size.height / 2f, size.height / 2f)
                                onDrawBehind {
                                    drawRoundRect(
                                        brush = when {
                                            isDone -> Brush.horizontalGradient(
                                                listOf(Color(0xFF9EB1CE), Color(0xFFE7EFFC))
                                            )
                                            isCurrent -> Brush.horizontalGradient(
                                                listOf(Color.White.copy(alpha = 0.45f), Color.White.copy(alpha = 0.25f))
                                            )
                                            else -> Brush.horizontalGradient(
                                                listOf(Color.White.copy(alpha = 0.10f), Color.White.copy(alpha = 0.08f))
                                            )
                                        },
                                        cornerRadius = corner
                                    )
                                }
                            }
                    )
                }

                AppVisualTheme.SOLAR_AMBER -> {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(if (isCurrent) 4.5.dp else 3.5.dp)
                            .drawWithCache {
                                val corner = CornerRadius(1.dp.toPx(), 1.dp.toPx())
                                onDrawBehind {
                                    drawRoundRect(
                                        color = when {
                                            isDone -> palette.primary
                                            isCurrent -> palette.primary.copy(alpha = 0.55f)
                                            else -> palette.borderHighlight.copy(alpha = 0.58f)
                                        },
                                        cornerRadius = corner
                                    )
                                }
                            }
                    )
                }
            }
        }
    }
}

/**
 * Miniature sculpted theme artwork for Settings & First-Install Setup theme pickers.
 * Faithfully previews each theme's unified atmosphere, line work, ring, and hardware card craft.
 */
@Composable
fun ThemeMiniArtPreview(
    theme: AppVisualTheme,
    isSelected: Boolean,
    modifier: Modifier = Modifier
) {
    val previewPalette = FocusThemePalette.from(theme)
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val corner = CornerRadius(14.dp.toPx(), 14.dp.toPx())

        drawRoundRect(
            color = previewPalette.background,
            cornerRadius = corner
        )

        when (theme) {
            AppVisualTheme.LIQUID_GLASS -> {
                // Soft smoked optical glow
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x368BA2C2), Color.Transparent),
                        center = Offset(w * 0.26f, h * 0.34f),
                        radius = maxOf(w, h) * 0.65f
                    ),
                    radius = maxOf(w, h) * 0.65f,
                    center = Offset(w * 0.26f, h * 0.34f)
                )
                // Whisper mist horizon curve at bottom
                val mistPath = Path().apply {
                    moveTo(4.dp.toPx(), h * 0.84f)
                    cubicTo(w * 0.32f, h * 0.78f, w * 0.68f, h * 0.88f, w - 4.dp.toPx(), h * 0.82f)
                }
                drawPath(
                    path = mistPath,
                    brush = Brush.horizontalGradient(
                        listOf(Color.Transparent, Color.White.copy(alpha = 0.22f), Color.Transparent)
                    ),
                    style = Stroke(width = 0.8.dp.toPx(), cap = StrokeCap.Round)
                )
                // Mini obsidian optical liquid glass lens orb on left
                val cx = w * 0.26f
                val cy = h * 0.48f
                val r = minOf(w, h) * 0.27f
                drawCircle(
                    brush = Brush.verticalGradient(
                        listOf(Color(0xFF141820), Color(0xFF050609))
                    ),
                    radius = r,
                    center = Offset(cx, cy)
                )
                drawCircle(
                    brush = Brush.linearGradient(
                        0.0f to Color.White.copy(alpha = 0.72f),
                        0.45f to Color.White.copy(alpha = 0.10f),
                        1.0f to Color.White.copy(alpha = 0.42f),
                        start = Offset(cx - r, cy - r),
                        end = Offset(cx + r, cy + r)
                    ),
                    radius = r,
                    center = Offset(cx, cy),
                    style = Stroke(width = 0.9.dp.toPx())
                )
                drawArc(
                    brush = Brush.sweepGradient(listOf(Color(0xFF6B7482), Color(0xFFFFFFFF), Color(0xFF6B7482))),
                    startAngle = -90f,
                    sweepAngle = 240f,
                    useCenter = false,
                    topLeft = Offset(cx - r + 1.dp.toPx(), cy - r + 1.dp.toPx()),
                    size = Size((r - 1.dp.toPx()) * 2f, (r - 1.dp.toPx()) * 2f),
                    style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round)
                )
                // Mini obsidian glass card on right with diagonal specular rim
                val cardX = w * 0.48f
                val cardW = w * 0.44f
                val cardH = h * 0.50f
                val cardY = (h - cardH) * 0.46f
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        listOf(Color(0xE010141B), Color(0xF005070B))
                    ),
                    topLeft = Offset(cardX, cardY),
                    size = Size(cardW, cardH),
                    cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                )
                drawRoundRect(
                    brush = Brush.linearGradient(
                        0.0f to Color.White.copy(alpha = 0.72f),
                        0.45f to Color.White.copy(alpha = 0.08f),
                        1.0f to Color.White.copy(alpha = 0.40f),
                        start = Offset(cardX, cardY),
                        end = Offset(cardX + cardW, cardY + cardH)
                    ),
                    topLeft = Offset(cardX, cardY),
                    size = Size(cardW, cardH),
                    cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
                    style = Stroke(width = 0.9.dp.toPx())
                )
                drawRoundRect(
                    color = Color(0xFFEAF0FA).copy(alpha = 0.85f),
                    topLeft = Offset(cardX + 8.dp.toPx(), cardY + cardH * 0.34f),
                    size = Size(cardW * 0.56f, 2.8.dp.toPx()),
                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                )
                drawRoundRect(
                    color = Color(0xFF8A93A2).copy(alpha = 0.45f),
                    topLeft = Offset(cardX + 8.dp.toPx(), cardY + cardH * 0.62f),
                    size = Size(cardW * 0.36f, 2.2.dp.toPx()),
                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                )
            }

            AppVisualTheme.NOTHING_DOT -> {
                // Symmetrical minimal dim LED micro-dot fade along top and bottom edges
                val dotPitch = 7.5.dp.toPx()
                val dotR = 0.68.dp.toPx()
                val cols = ((w - dotPitch) / dotPitch).toInt().coerceAtLeast(1)
                val x0 = (w - (cols - 1) * dotPitch) * 0.5f
                val bandH = h * 0.28f
                val rows = (bandH / dotPitch).toInt().coerceAtLeast(1)
                for (r in 0..rows) {
                    val yTop = 3.2.dp.toPx() + r * dotPitch
                    val fade = (1f - (yTop / bandH)).coerceIn(0f, 1f)
                    val a = fade * fade * 0.40f
                    if (a < 0.02f) continue
                    val yBot = h - yTop
                    for (c in 0 until cols) {
                        val cxDot = x0 + c * dotPitch
                        // Top dot
                        drawCircle(
                            color = previewPalette.primary.copy(alpha = a * 0.22f),
                            radius = dotR * 2.6f,
                            center = Offset(cxDot, yTop)
                        )
                        drawCircle(
                            color = previewPalette.primarySecondary.copy(alpha = a),
                            radius = dotR,
                            center = Offset(cxDot, yTop)
                        )
                        // Matching bottom dot
                        drawCircle(
                            color = previewPalette.primary.copy(alpha = a * 0.22f),
                            radius = dotR * 2.6f,
                            center = Offset(cxDot, yBot)
                        )
                        drawCircle(
                            color = previewPalette.primarySecondary.copy(alpha = a),
                            radius = dotR,
                            center = Offset(cxDot, yBot)
                        )
                    }
                }
                // Mini Precision 16-LED Nothing Red ring on left
                val cx = w * 0.28f
                val cy = h * 0.50f
                val r = minOf(w, h) * 0.26f
                val dots = 16
                for (i in 0 until dots) {
                    val rad = Math.toRadians(-90.0 + (360.0 / dots) * i)
                    val px = cx + (r * cos(rad)).toFloat()
                    val py = cy + (r * sin(rad)).toFloat()
                    val active = i < 11
                    drawCircle(
                        color = if (active) previewPalette.primary else Color(0xFF3E3E4C),
                        radius = if (active) 1.5.dp.toPx() else 0.95.dp.toPx(),
                        center = Offset(px, py)
                    )
                }
                // Matte anodized hardware module on right with subtle top bevel & red LED
                val cardX = w * 0.49f
                val cardW = w * 0.41f
                val cardH = h * 0.48f
                val cardY = (h - cardH) * 0.5f
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        listOf(Color(0xFF1C1C24), Color(0xFF111116))
                    ),
                    topLeft = Offset(cardX, cardY),
                    size = Size(cardW, cardH),
                    cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx())
                )
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.20f), previewPalette.borderHighlight, previewPalette.border)
                    ),
                    topLeft = Offset(cardX, cardY),
                    size = Size(cardW, cardH),
                    cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx()),
                    style = Stroke(width = 0.8.dp.toPx())
                )
                val ledCenter = Offset(cardX + cardW - 6.dp.toPx(), cardY + 6.dp.toPx())
                drawCircle(color = previewPalette.primary.copy(alpha = 0.26f), radius = 3.2.dp.toPx(), center = ledCenter)
                drawCircle(color = previewPalette.primary, radius = 1.35.dp.toPx(), center = ledCenter)

                for (d in 0 until 5) {
                    drawCircle(
                        color = if (d < 3) Color.White.copy(alpha = 0.88f) else Color(0xFF3F3F4D),
                        radius = 1.25.dp.toPx(),
                        center = Offset(cardX + 8.dp.toPx() + d * 6.dp.toPx(), cardY + cardH * 0.64f)
                    )
                }
            }

            AppVisualTheme.SOLAR_AMBER -> {
                // Warm dusk solar glow
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(previewPalette.primary.copy(alpha = 0.24f), Color.Transparent),
                        center = Offset(w * 0.28f, h * 0.46f),
                        radius = maxOf(w, h) * 0.58f
                    ),
                    radius = maxOf(w, h) * 0.58f,
                    center = Offset(w * 0.28f, h * 0.46f)
                )
                // Single warm dusk horizon line
                val duskPath = Path().apply {
                    moveTo(4.dp.toPx(), h * 0.84f)
                    cubicTo(w * 0.34f, h * 0.77f, w * 0.68f, h * 0.87f, w - 4.dp.toPx(), h * 0.81f)
                }
                drawPath(
                    path = duskPath,
                    brush = Brush.horizontalGradient(
                        listOf(Color.Transparent, previewPalette.primary.copy(alpha = 0.38f), Color.Transparent)
                    ),
                    style = Stroke(width = 0.85.dp.toPx(), cap = StrokeCap.Round)
                )
                // Mini chronograph tick dial
                val cx = w * 0.26f
                val cy = h * 0.48f
                val r = minOf(w, h) * 0.27f
                val ticks = 24
                for (i in 0 until ticks) {
                    val rad = Math.toRadians(-90.0 + (360.0 / ticks) * i)
                    val isMajor = i % 6 == 0
                    val inner = r - if (isMajor) 3.dp.toPx() else 1.4.dp.toPx()
                    val outer = r + if (isMajor) 2.dp.toPx() else 0.9.dp.toPx()
                    drawLine(
                        color = if (i < 16) previewPalette.primary else previewPalette.borderHighlight,
                        start = Offset(cx + (inner * cos(rad)).toFloat(), cy + (inner * sin(rad)).toFloat()),
                        end = Offset(cx + (outer * cos(rad)).toFloat(), cy + (outer * sin(rad)).toFloat()),
                        strokeWidth = if (isMajor) 1.4.dp.toPx() else 0.8.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
                // Mini machined instrument panel
                val cardX = w * 0.48f
                val cardW = w * 0.44f
                val cardH = h * 0.50f
                val cardY = (h - cardH) * 0.46f
                drawRoundRect(
                    color = previewPalette.surfaceElevated,
                    topLeft = Offset(cardX, cardY),
                    size = Size(cardW, cardH),
                    cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx())
                )
                drawRoundRect(
                    color = previewPalette.primary.copy(alpha = 0.32f),
                    topLeft = Offset(cardX, cardY),
                    size = Size(cardW, cardH),
                    cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx()),
                    style = Stroke(width = 0.8.dp.toPx())
                )
                drawRoundRect(
                    color = previewPalette.primary.copy(alpha = 0.88f),
                    topLeft = Offset(cardX + 9.dp.toPx(), cardY + cardH * 0.48f),
                    size = Size(cardW * 0.58f, 2.8.dp.toPx()),
                    cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx())
                )
            }
        }

        // Crisp outer framing stroke
        drawRoundRect(
            color = if (isSelected) previewPalette.primary.copy(alpha = 0.74f) else previewPalette.borderHighlight.copy(alpha = 0.45f),
            cornerRadius = corner,
            style = Stroke(width = if (isSelected) 1.4.dp.toPx() else 0.8.dp.toPx())
        )
    }
}
