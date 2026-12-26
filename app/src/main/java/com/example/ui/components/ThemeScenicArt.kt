package com.example.ui.components

import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
 * Page-aware framing role for the unified minimal line-work & atmospheric horizon layer.
 * Every screen keeps foreground cards in a crisp safe corridor with zero competing overlaps.
 */
enum class ScenicPageVariant {
    HOME,
    SCHEDULE,
    STATS,
    SETTINGS,
    SHARE,
    BACKUP,
    SETUP,
    LOCK
}

/**
 * Unified single-concept minimal line-work & atmospheric horizon overlay paired seamlessly
 * over [ThemeBackdropLayer]'s pure expressive ambient light.
 *
 * Each theme speaks ONE deliberate visual language with zero overlapping motifs:
 * - **Nothing Dot** (`Precision Nothing OS Hardware Minimal`):
 *   Quiet uniform micro-dot edge fade + crisp outer Glyph light rails & corner registration
 *   ticks + a centered surgical Nothing Red horizon calibration LED (lower band omitted on
 *   Stats & Settings).
 * - **Liquid Glass** (`Smoked Obsidian Optics & Quiet Mist Horizon`):
 *   One gossamer upper optical refraction curve + one serene translucent mist horizon curve
 *   along the lower edge (omitted on Stats & Settings). Zero prism circles, stars, or leaves.
 * - **Solar Amber** (`Warm Dusk Horizon & Sunlit Instrument`):
 *   One expansive upper celestial meridian arc with whisper-fine degree ticks + one velvety
 *   sunlit dusk-ridge horizon curve along the lower edge (omitted on Stats & Settings).
 *   Zero rotating wheels, wavy wind streams, stars, or leaves.
 */
/**
 * Computes the continuous cumulative vertical scroll offset in pixels for a [LazyListState]
 * without triggering recomposition on scroll frames.
 */
@Composable
fun rememberLazyListScrollOffsetProvider(listState: LazyListState): () -> Float {
    val itemSizes = remember(listState) { HashMap<Int, Int>() }
    return remember(listState) {
        {
            val layoutInfo = listState.layoutInfo
            for (item in layoutInfo.visibleItemsInfo) {
                itemSizes[item.index] = item.size
            }
            val spacing = layoutInfo.mainAxisItemSpacing
            val firstIndex = listState.firstVisibleItemIndex
            var total = listState.firstVisibleItemScrollOffset.toFloat()
            for (i in 0 until firstIndex) {
                total += (itemSizes[i] ?: 220) + spacing
            }
            total
        }
    }
}

internal fun scenicLineVisibility(
    theme: AppVisualTheme,
    variant: ScenicPageVariant
): Pair<Boolean, Boolean> {
    val showTopLine = when (theme) {
        AppVisualTheme.LIQUID_GLASS, AppVisualTheme.SOLAR_AMBER -> {
            variant != ScenicPageVariant.LOCK &&
                variant != ScenicPageVariant.STATS &&
                variant != ScenicPageVariant.SCHEDULE &&
                variant != ScenicPageVariant.SHARE
        }
        AppVisualTheme.NOTHING_DOT -> true
    }

    val showLowerHorizon = when (theme) {
        AppVisualTheme.LIQUID_GLASS, AppVisualTheme.SOLAR_AMBER -> {
            variant != ScenicPageVariant.LOCK &&
                variant != ScenicPageVariant.STATS &&
                variant != ScenicPageVariant.SETTINGS
        }
        AppVisualTheme.NOTHING_DOT -> {
            variant != ScenicPageVariant.STATS && variant != ScenicPageVariant.SETTINGS
        }
    }

    return showTopLine to showLowerHorizon
}

@Composable
fun ThemeScenicBackdropOverlay(
    variant: ScenicPageVariant,
    modifier: Modifier = Modifier,
    palette: FocusThemePalette = LocalFocusTheme.current,
    scrollOffsetProvider: () -> Float = { 0f }
) {
    val animationsEnabled = LocalAnimationsEnabled.current
    val breath = if (animationsEnabled) {
        val transition = rememberInfiniteTransition(label = "unified_line_horizon_motion")
        val animated by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 8200, easing = EaseInOutSine),
                repeatMode = RepeatMode.Reverse
            ),
            label = "unified_breath_phase"
        )
        animated
    } else {
        0.5f
    }

    val (showTopLine, showLowerHorizon) = scenicLineVisibility(palette.theme, variant)

    Canvas(modifier = modifier.fillMaxSize()) {
        if (size.width <= 0f || size.height <= 0f) return@Canvas
        val scrollOffsetPx = scrollOffsetProvider().coerceAtLeast(0f)
        when (palette.theme) {
            AppVisualTheme.NOTHING_DOT -> drawNothingHardwareFraming(
                palette = palette,
                variant = variant,
                showLowerHorizon = showLowerHorizon,
                breath = breath,
                scrollOffsetPx = scrollOffsetPx
            )
            AppVisualTheme.LIQUID_GLASS -> drawLiquidGlassHorizonCraft(
                variant = variant,
                showTopLine = showTopLine,
                showLowerHorizon = showLowerHorizon,
                breath = breath,
                scrollOffsetPx = scrollOffsetPx
            )
            AppVisualTheme.SOLAR_AMBER -> drawSolarAmberHorizonCraft(
                palette = palette,
                variant = variant,
                showTopLine = showTopLine,
                showLowerHorizon = showLowerHorizon,
                breath = breath,
                scrollOffsetPx = scrollOffsetPx
            )
        }
    }
}

/**
 * DOT — Clean Minimal Symmetrical Dot-Matrix Atmosphere.
 *
 * Pure uniform Nothing LED micro-dot edge fade along the upper viewport mirrored with the
 * exact same dim color, dot geometry, and minimal falloff along the bottom edge (omitted
 * on Stats & Settings utility pages) — zero heavy horizon lines, arcs, or bright blooms.
 */
private fun DrawScope.drawNothingHardwareFraming(
    palette: FocusThemePalette,
    variant: ScenicPageVariant,
    showLowerHorizon: Boolean,
    breath: Float,
    scrollOffsetPx: Float
) {
    val w = size.width
    val h = size.height

    val pitch = 20.dp.toPx()
    val dotR = 1.25.dp.toPx()
    val cols = ((w - pitch) / pitch).toInt().coerceAtLeast(1)
    val xStart = (w - (cols - 1) * pitch) * 0.5f

    val peakAlpha = 0.36f + breath * 0.06f
    val haloRadius = dotR * 3.4f
    val pinpointRadius = dotR * 0.42f

    // 1. Airy precision Nothing LED micro-dot matrix along the top edge (scrolls with page)
    val topBandH = h * (if (variant == ScenicPageVariant.LOCK) 0.155f else 0.235f)
    val topRows = (topBandH / pitch).toInt().coerceAtLeast(1)
    if (scrollOffsetPx < topBandH + haloRadius) {
        translate(top = -scrollOffsetPx) {
            for (r in 0..topRows) {
                val y = pitch * 0.55f + r * pitch
                if (y > topBandH) break
                if (y - scrollOffsetPx + haloRadius < 0f) continue
                val t = (1f - (y / topBandH)).coerceIn(0f, 1f)
                val vFade = t * t * (3f - 2f * t)
                val alpha = vFade * peakAlpha
                if (alpha < 0.01f) continue
                for (c in 0 until cols) {
                    val x = xStart + c * pitch
                    val nx = ((x / w) - 0.5f) * 2f
                    val hFade = (1f - nx * nx * 0.20f).coerceIn(0.62f, 1f)
                    val dotAlpha = alpha * hFade
                    val center = Offset(x, y)
                    drawCircle(
                        brush = Brush.radialGradient(
                            0.00f to palette.primary.copy(alpha = dotAlpha * 0.42f),
                            0.45f to palette.primary.copy(alpha = dotAlpha * 0.14f),
                            1.00f to Color.Transparent,
                            center = center,
                            radius = haloRadius
                        ),
                        radius = haloRadius,
                        center = center
                    )
                    drawCircle(
                        color = palette.primarySecondary.copy(alpha = (dotAlpha * 1.10f).coerceAtMost(0.55f)),
                        radius = dotR,
                        center = center
                    )
                    drawCircle(
                        color = Color(0xFFFF9AA0).copy(alpha = (dotAlpha * 0.72f).coerceAtMost(0.45f)),
                        radius = pinpointRadius,
                        center = center
                    )
                }
            }
        }
    }

    // 2. Matching minimal dim LED micro-dot matrix along the bottom edge
    // (omitted on Stats, Settings, and Lock screen so Dot lock screen keeps top dots only)
    if (showLowerHorizon && variant != ScenicPageVariant.LOCK) {
        val bottomBandH = h * (if (variant == ScenicPageVariant.LOCK) 0.155f else 0.220f)
        val bottomBandTop = h - bottomBandH
        val bottomRows = (bottomBandH / pitch).toInt().coerceAtLeast(1)
        for (r in 0..bottomRows) {
            val y = h - pitch * 0.55f - r * pitch
            if (y < bottomBandTop) break
            val t = ((y - bottomBandTop) / bottomBandH).coerceIn(0f, 1f)
            val vFade = t * t * (3f - 2f * t)
            val alpha = vFade * peakAlpha
            if (alpha < 0.01f) continue
            for (c in 0 until cols) {
                val x = xStart + c * pitch
                val nx = ((x / w) - 0.5f) * 2f
                val hFade = (1f - nx * nx * 0.20f).coerceIn(0.62f, 1f)
                val dotAlpha = alpha * hFade
                val center = Offset(x, y)
                drawCircle(
                    brush = Brush.radialGradient(
                        0.00f to palette.primary.copy(alpha = dotAlpha * 0.42f),
                        0.45f to palette.primary.copy(alpha = dotAlpha * 0.14f),
                        1.00f to Color.Transparent,
                        center = center,
                        radius = haloRadius
                    ),
                    radius = haloRadius,
                    center = center
                )
                drawCircle(
                    color = palette.primarySecondary.copy(alpha = (dotAlpha * 1.10f).coerceAtMost(0.55f)),
                    radius = dotR,
                    center = center
                )
                drawCircle(
                    color = Color(0xFFFF9AA0).copy(alpha = (dotAlpha * 0.72f).coerceAtMost(0.45f)),
                    radius = pinpointRadius,
                    center = center
                )
            }
        }
    }
}

/**
 * LIQUID GLASS — Smoked Obsidian Optics & Quiet Mist Horizon.
 *
 * Balanced, zero-clutter atmospheric composition:
 * 1. One sweeping gossamer optical refraction curve gliding calmly across the upper atmosphere.
 * 2. One single serene misty horizon contour anchored at the lower viewport (omitted on Stats, Settings & Lock).
 */
private fun DrawScope.drawLiquidGlassHorizonCraft(
    variant: ScenicPageVariant,
    showTopLine: Boolean,
    showLowerHorizon: Boolean,
    breath: Float,
    scrollOffsetPx: Float
) {
    val w = size.width
    val h = size.height
    val driftY = (breath - 0.5f) * 6.dp.toPx()

    // 1. Single gossamer optical refraction curve in the quiet upper sky (scrolls with page)
    if (showTopLine) {
        val upperY = when (variant) {
            ScenicPageVariant.HOME -> h * 0.155f
            ScenicPageVariant.LOCK -> h * 0.125f
            else -> h * 0.145f
        } + driftY

        val invertCurve = variant == ScenicPageVariant.SCHEDULE || variant == ScenicPageVariant.SETTINGS
        val lift = h * 0.036f * (if (invertCurve) -1f else 1f)
        val maxTopExtent = upperY + kotlin.math.abs(lift) + 12.dp.toPx()

        if (scrollOffsetPx < maxTopExtent) {
            val refractionPath = Path().apply {
                moveTo(-w * 0.04f, upperY + lift * 0.45f)
                cubicTo(
                    w * 0.28f, upperY - lift,
                    w * 0.72f, upperY + lift * 0.95f,
                    w * 1.04f, upperY - lift * 0.35f
                )
            }

            translate(top = -scrollOffsetPx) {
                // Soft diffused glass-refraction halo behind the hairline
                drawPath(
                    path = refractionPath,
                    brush = Brush.horizontalGradient(
                        0.0f to Color.Transparent,
                        0.22f to Color(0xFFBBD0EE).copy(alpha = 0.032f + breath * 0.012f),
                        0.52f to Color.White.copy(alpha = 0.048f + breath * 0.014f),
                        0.80f to Color(0xFFAEC3E2).copy(alpha = 0.028f),
                        1.0f to Color.Transparent
                    ),
                    style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
                )
                // Razor-clean pearl specular filament
                drawPath(
                    path = refractionPath,
                    brush = Brush.horizontalGradient(
                        0.0f to Color.Transparent,
                        0.20f to Color(0xFFC9DAF4).copy(alpha = 0.10f),
                        0.52f to Color.White.copy(alpha = 0.18f + breath * 0.05f),
                        0.82f to Color(0xFFC9DAF4).copy(alpha = 0.09f),
                        1.0f to Color.Transparent
                    ),
                    style = Stroke(width = 0.85.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }
    }

    // 2. Single calm atmospheric mist horizon silhouette at bottom (omitted on Stats, Settings & Lock)
    if (showLowerHorizon) {
        val baseY = h * (if (variant == ScenicPageVariant.LOCK) 0.915f else 0.895f)
        val crestAmp = h * (if (variant == ScenicPageVariant.LOCK) 0.026f else 0.038f)
        val shift = when (variant) {
            ScenicPageVariant.SCHEDULE, ScenicPageVariant.SHARE -> 0.56f
            else -> 0.44f
        }

        val mistFill = Path().apply {
            moveTo(0f, h)
            lineTo(0f, baseY + crestAmp * 0.45f)
            cubicTo(
                w * (shift - 0.18f), baseY - crestAmp,
                w * (shift + 0.24f), baseY + crestAmp * 0.55f,
                w, baseY - crestAmp * 0.22f
            )
            lineTo(w, h)
            close()
        }

        drawPath(
            path = mistFill,
            brush = Brush.verticalGradient(
                0.0f to Color(0xFF9EB4D4).copy(alpha = 0.095f + breath * 0.02f),
                0.55f to Color(0xFF3E4B61).copy(alpha = 0.042f),
                1.0f to Color.Transparent,
                startY = baseY - crestAmp,
                endY = h
            )
        )

        val mistRim = Path().apply {
            moveTo(0f, baseY + crestAmp * 0.45f)
            cubicTo(
                w * (shift - 0.18f), baseY - crestAmp,
                w * (shift + 0.24f), baseY + crestAmp * 0.55f,
                w, baseY - crestAmp * 0.22f
            )
        }
        drawPath(
            path = mistRim,
            brush = Brush.horizontalGradient(
                0.0f to Color.Transparent,
                0.22f to Color(0xFFD5E4FA).copy(alpha = 0.13f),
                0.52f to Color.White.copy(alpha = 0.20f + breath * 0.05f),
                0.82f to Color(0xFFD5E4FA).copy(alpha = 0.11f),
                1.0f to Color.Transparent
            ),
            style = Stroke(width = 0.9.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}

/**
 * SOLAR AMBER — Warm Dusk Horizon & Sunlit Instrument.
 *
 * Balanced, zero-clutter atmospheric composition:
 * 1. One expansive upper celestial meridian arc with 5 whisper-delicate golden degree ticks
 *    and a centered micro-diamond mark (never a giant competing circle).
 * 2. One velvety sunlit dusk-ridge horizon curve at the lower edge (omitted on Stats, Settings & Lock).
 */
private fun DrawScope.drawSolarAmberHorizonCraft(
    palette: FocusThemePalette,
    variant: ScenicPageVariant,
    showTopLine: Boolean,
    showLowerHorizon: Boolean,
    breath: Float,
    scrollOffsetPx: Float
) {
    val w = size.width
    val h = size.height

    // 1. Expansive upper celestial meridian arc (gentle horizontal sweep across upper sky, scrolls with page)
    if (showTopLine) {
        val apexY = when (variant) {
            ScenicPageVariant.HOME -> h * 0.145f
            ScenicPageVariant.LOCK -> h * 0.120f
            else -> h * 0.138f
        }
        val arcRadius = w * 1.25f
        val arcCenter = Offset(w * 0.5f, apexY + arcRadius)
        val spanDeg = 38f
        val startDeg = -90f - spanDeg * 0.5f
        val maxTopExtent = apexY + 42.dp.toPx()

        if (scrollOffsetPx < maxTopExtent) {
            translate(top = -scrollOffsetPx) {
                // Subtle sunlit atmospheric halo along the meridian arc
                drawArc(
                    brush = Brush.horizontalGradient(
                        0.0f to Color.Transparent,
                        0.22f to palette.primary.copy(alpha = 0.045f + breath * 0.015f),
                        0.50f to Color(0xFFFFD873).copy(alpha = 0.065f + breath * 0.02f),
                        0.78f to palette.primary.copy(alpha = 0.045f + breath * 0.015f),
                        1.0f to Color.Transparent
                    ),
                    startAngle = startDeg,
                    sweepAngle = spanDeg,
                    useCenter = false,
                    topLeft = Offset(arcCenter.x - arcRadius, arcCenter.y - arcRadius),
                    size = Size(arcRadius * 2f, arcRadius * 2f),
                    style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
                )

                // Crisp meridian hairline
                drawArc(
                    brush = Brush.horizontalGradient(
                        0.0f to Color.Transparent,
                        0.20f to palette.primary.copy(alpha = 0.14f),
                        0.50f to Color(0xFFFFDF8A).copy(alpha = 0.24f + breath * 0.06f),
                        0.80f to palette.primary.copy(alpha = 0.14f),
                        1.0f to Color.Transparent
                    ),
                    startAngle = startDeg,
                    sweepAngle = spanDeg,
                    useCenter = false,
                    topLeft = Offset(arcCenter.x - arcRadius, arcCenter.y - arcRadius),
                    size = Size(arcRadius * 2f, arcRadius * 2f),
                    style = Stroke(width = 0.85.dp.toPx(), cap = StrokeCap.Round)
                )

                // 5 ultra-delicate radial degree ticks along the meridian arc + tiny centered golden diamond
                val tickOffsets = floatArrayOf(-12f, -6f, 0f, 6f, 12f)
                tickOffsets.forEach { degOffset ->
                    val rad = Math.toRadians((-90.0 + degOffset))
                    val px = arcCenter.x + (arcRadius * cos(rad)).toFloat()
                    val py = arcCenter.y + (arcRadius * sin(rad)).toFloat()
                    if (degOffset == 0f) {
                        val d = 2.3.dp.toPx()
                        val diamond = Path().apply {
                            moveTo(px, py - d)
                            lineTo(px + d, py)
                            lineTo(px, py + d)
                            lineTo(px - d, py)
                            close()
                        }
                        drawPath(
                            path = diamond,
                            color = Color(0xFFFFDF8A).copy(alpha = 0.42f + breath * 0.18f)
                        )
                    } else {
                        val len = if (degOffset == -6f || degOffset == 6f) 3.8.dp.toPx() else 2.6.dp.toPx()
                        val innerR = arcRadius - len * 0.5f
                        val outerR = arcRadius + len * 0.5f
                        drawLine(
                            color = palette.primary.copy(alpha = 0.22f + breath * 0.08f),
                            start = Offset(arcCenter.x + (innerR * cos(rad)).toFloat(), arcCenter.y + (innerR * sin(rad)).toFloat()),
                            end = Offset(arcCenter.x + (outerR * cos(rad)).toFloat(), arcCenter.y + (outerR * sin(rad)).toFloat()),
                            strokeWidth = 0.85.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                }
            }
        }
    }

    // 2. Single velvety sunlit dusk-ridge horizon curve along bottom (omitted on Stats, Settings & Lock)
    if (showLowerHorizon) {
        val baseY = h * (if (variant == ScenicPageVariant.LOCK) 0.915f else 0.895f)
        val ridgeAmp = h * (if (variant == ScenicPageVariant.LOCK) 0.026f else 0.038f)
        val crestBias = when (variant) {
            ScenicPageVariant.SCHEDULE, ScenicPageVariant.SHARE -> 0.58f
            else -> 0.42f
        }

        val ridgeFill = Path().apply {
            moveTo(0f, h)
            lineTo(0f, baseY + ridgeAmp * 0.40f)
            cubicTo(
                w * (crestBias - 0.16f), baseY - ridgeAmp,
                w * (crestBias + 0.24f), baseY + ridgeAmp * 0.50f,
                w, baseY - ridgeAmp * 0.18f
            )
            lineTo(w, h)
            close()
        }

        drawPath(
            path = ridgeFill,
            brush = Brush.verticalGradient(
                0.0f to palette.primary.copy(alpha = 0.115f + breath * 0.025f),
                0.55f to palette.primaryDeep.copy(alpha = 0.048f),
                1.0f to Color.Transparent,
                startY = baseY - ridgeAmp,
                endY = h
            )
        )

        val ridgeRim = Path().apply {
            moveTo(0f, baseY + ridgeAmp * 0.40f)
            cubicTo(
                w * (crestBias - 0.16f), baseY - ridgeAmp,
                w * (crestBias + 0.24f), baseY + ridgeAmp * 0.50f,
                w, baseY - ridgeAmp * 0.18f
            )
        }
        drawPath(
            path = ridgeRim,
            brush = Brush.horizontalGradient(
                0.0f to Color.Transparent,
                0.20f to palette.primary.copy(alpha = 0.16f),
                0.50f to Color(0xFFFFDE82).copy(alpha = 0.28f + breath * 0.07f),
                0.82f to palette.primary.copy(alpha = 0.15f),
                1.0f to Color.Transparent
            ),
            style = Stroke(width = 0.95.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}

/**
 * Quiet, cohesive architectural closing footer used on secondary utility screens such as
 * Backup & Restore—strictly matching the unified single-motif language of each theme.
 */
@Composable
fun ThemeScenicVignetteFooter(
    caption: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    palette: FocusThemePalette = LocalFocusTheme.current
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(22.dp)
        ) {
            val w = size.width
            val cy = size.height * 0.5f
            val cx = w * 0.5f
            val gap = 14.dp.toPx()

            when (palette.theme) {
                AppVisualTheme.NOTHING_DOT -> {
                    // Clean precision hairline with centered surgical red LED
                    drawLine(
                        brush = Brush.horizontalGradient(
                            0f to Color.Transparent,
                            1f to palette.borderHighlight.copy(alpha = 0.65f),
                            startX = w * 0.12f,
                            endX = (cx - gap).coerceAtLeast(w * 0.12f + 1f)
                        ),
                        start = Offset(w * 0.12f, cy),
                        end = Offset(cx - gap, cy),
                        strokeWidth = 0.8.dp.toPx()
                    )
                    drawLine(
                        brush = Brush.horizontalGradient(
                            0f to palette.borderHighlight.copy(alpha = 0.65f),
                            1f to Color.Transparent,
                            startX = (cx + gap).coerceAtLeast(1f),
                            endX = (w * 0.88f).coerceAtLeast(cx + gap + 1f)
                        ),
                        start = Offset(cx + gap, cy),
                        end = Offset(w * 0.88f, cy),
                        strokeWidth = 0.8.dp.toPx()
                    )
                    drawCircle(color = palette.primary.copy(alpha = 0.24f), radius = 5.dp.toPx(), center = Offset(cx, cy))
                    drawCircle(color = palette.primary, radius = 2.dp.toPx(), center = Offset(cx, cy))
                }

                AppVisualTheme.LIQUID_GLASS -> {
                    val lineBrush = Brush.horizontalGradient(
                        0f to Color.Transparent,
                        0.32f to Color.White.copy(alpha = 0.14f),
                        0.5f to Color.White.copy(alpha = 0.28f),
                        0.68f to Color.White.copy(alpha = 0.14f),
                        1f to Color.Transparent
                    )
                    drawLine(
                        brush = lineBrush,
                        start = Offset(w * 0.12f, cy),
                        end = Offset(w * 0.88f, cy),
                        strokeWidth = 0.8.dp.toPx()
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.22f),
                        radius = 4.2.dp.toPx(),
                        center = Offset(cx, cy)
                    )
                    drawCircle(
                        color = Color(0xFFEAF2FF),
                        radius = 1.6.dp.toPx(),
                        center = Offset(cx, cy)
                    )
                }

                AppVisualTheme.SOLAR_AMBER -> {
                    drawLine(
                        brush = Brush.horizontalGradient(
                            0f to Color.Transparent,
                            1f to palette.primary.copy(alpha = 0.36f),
                            startX = w * 0.12f,
                            endX = (cx - gap).coerceAtLeast(w * 0.12f + 1f)
                        ),
                        start = Offset(w * 0.12f, cy),
                        end = Offset(cx - gap, cy),
                        strokeWidth = 0.85.dp.toPx()
                    )
                    drawLine(
                        brush = Brush.horizontalGradient(
                            0f to palette.primary.copy(alpha = 0.36f),
                            1f to Color.Transparent,
                            startX = (cx + gap).coerceAtLeast(1f),
                            endX = (w * 0.88f).coerceAtLeast(cx + gap + 1f)
                        ),
                        start = Offset(cx + gap, cy),
                        end = Offset(w * 0.88f, cy),
                        strokeWidth = 0.85.dp.toPx()
                    )
                    val d = 3.2.dp.toPx()
                    val diamond = Path().apply {
                        moveTo(cx, cy - d)
                        lineTo(cx + d, cy)
                        lineTo(cx, cy + d)
                        lineTo(cx - d, cy)
                        close()
                    }
                    drawPath(path = diamond, color = palette.primary.copy(alpha = 0.80f))
                }
            }
        }

        Text(
            text = caption.uppercase(),
            fontFamily = if (palette.isNothingDot) palette.displayFont else JetBrainsMono,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 2.sp,
            color = palette.textSecondary.copy(alpha = 0.78f),
            textAlign = TextAlign.Center
        )
        Text(
            text = subtitle,
            fontFamily = palette.bodyFont,
            fontSize = 11.5.sp,
            color = palette.textSecondary.copy(alpha = 0.56f),
            textAlign = TextAlign.Center
        )
    }
}
