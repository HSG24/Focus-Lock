package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp as lerpGlassColor
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.FocusThemePalette
import com.example.ui.theme.LocalFocusTheme

/**
 * Unified bespoke surface styling modifier across the entire app.
 *
 * Each of the 3 visual themes renders its own deliberate, overlap-free architectural surface craft:
 * - **Liquid Glass**: Deep smoked obsidian glass with a whisper-soft specular upper sheen,
 *   luminous top-lit pearl bevel rim, and smooth spring touch refraction.
 * - **Nothing Dot**: Precision matte obsidian hardware module with crisp industrial hairline
 *   border, subtle top-edge machining highlight, and a single surgical Nothing Red telemetry
 *   micro-LED reserved exclusively for elevated/active panels.
 * - **Solar Amber**: Machined warm-carbon instrument panel with brushed-amber top rim
 *   and ultra-delicate architectural corner registration brackets (`┌ ┐ └ ┘`) on full cards.
 */
fun Modifier.focusGlassPanel(
    shape: Shape,
    palette: FocusThemePalette? = null,
    elevated: Boolean = false,
    isPressed: Boolean = false,
    @Suppress("UNUSED_PARAMETER") shimmer: Boolean = false,
    highlightAccent: Color? = null,
    @Suppress("UNUSED_PARAMETER") borderWidth: Dp = 0.dp,
    showOrnaments: Boolean = true
): Modifier = composed {
    val activePalette = palette ?: LocalFocusTheme.current
    val pressBloom by animateFloatAsState(
        targetValue = if (isPressed) 1f else 0f,
        animationSpec = spring(
            dampingRatio = 0.78f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "surface_press_bloom"
    )

    when {
        activePalette.isLiquidGlass -> {
            val smokeBase = if (elevated) Color(0xA6111B30) else Color(0x880B1221)
            val topSpecAlpha = (if (elevated) 0.16f else 0.105f) + pressBloom * 0.06f
            val midTintAlpha = (if (elevated) 0.055f else 0.036f) + pressBloom * 0.025f
            val bottomCatchAlpha = (if (elevated) 0.075f else 0.048f) + pressBloom * 0.024f
            val rimAccent = highlightAccent ?: activePalette.primary

            this
                .clip(shape)
                .background(smokeBase, shape)
                .drawWithContent {
                    val w = size.width
                    val h = size.height
                    val outline = shape.createOutline(size, layoutDirection, this)

                    // 1. Deep optical smoked-glass cyan-indigo caustic body gradient
                    drawOutline(
                        outline = outline,
                        brush = Brush.verticalGradient(
                            0.0f to (highlightAccent ?: Color(0xFFE0F2FE)).copy(alpha = topSpecAlpha),
                            0.28f to Color(0xFF93C5FD).copy(alpha = midTintAlpha),
                            0.74f to Color(0xFF040712).copy(alpha = 0.24f),
                            1.0f to Color(0xFF818CF8).copy(alpha = bottomCatchAlpha)
                        )
                    )

                    // 2. Crisp upper frosted specular wash
                    val sheenH = (h * 0.26f).coerceAtLeast(1f)
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFFEAF6FF).copy(alpha = 0.085f + pressBloom * 0.055f),
                                Color.Transparent
                            ),
                            startY = 0f,
                            endY = sheenH
                        ),
                        size = Size(w, sheenH)
                    )

                    // 3. Highlight accent optical refraction aura
                    if (highlightAccent != null && w > 0f && h > 0f) {
                        drawOutline(
                            outline = outline,
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    highlightAccent.copy(alpha = 0.16f),
                                    Color.Transparent
                                ),
                                center = Offset(w * 0.18f, h * 0.18f),
                                radius = maxOf(w, h) * 0.85f
                            )
                        )
                    }

                    // 4. Interactive press refraction bloom
                    if (pressBloom > 0.01f) {
                        drawOutline(
                            outline = outline,
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    activePalette.primary.copy(alpha = 0.14f * pressBloom),
                                    Color.Transparent
                                ),
                                center = Offset(w * 0.5f, h * 0.38f),
                                radius = (maxOf(w, h) * 0.72f).coerceAtLeast(1f)
                            )
                        )
                    }

                    drawContent()

                    // 5. Crisp 360-degree top-lit frosted glass bevel rim
                    drawOutline(
                        outline = outline,
                        brush = Brush.verticalGradient(
                            0.0f to lerpGlassColor(Color.White, rimAccent, 0.35f).copy(
                                alpha = (if (elevated) 0.44f else 0.30f) + pressBloom * 0.16f
                            ),
                            0.32f to Color(0xFFC8E4FF).copy(alpha = 0.13f),
                            0.74f to Color(0xFF818CF8).copy(alpha = 0.11f),
                            1.0f to Color.White.copy(alpha = 0.24f)
                        ),
                        style = Stroke(width = 0.9.dp.toPx())
                    )
                }
        }

        activePalette.isNothingDot -> {
            // Precision Nothing OS Hardware Minimal: matte graphite module, crisp technical hairline,
            // zero noisy corner dot clusters, surgical red telemetry LED only on active/elevated hero cards.
            val fill = when {
                highlightAccent != null -> Color(0xFF15090B)
                elevated -> activePalette.surfaceElevated
                else -> activePalette.surface
            }

            this
                .clip(shape)
                .background(fill, shape)
                .drawWithContent {
                    val w = size.width
                    val h = size.height
                    val outline = shape.createOutline(size, layoutDirection, this)

                    // Whisper-thin top matte hardware highlight
                    val topWashH = (h * 0.18f).coerceAtLeast(1f)
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = if (elevated) 0.032f else 0.018f),
                                Color.Transparent
                            ),
                            startY = 0f,
                            endY = topWashH
                        ),
                        size = Size(w, topWashH)
                    )

                    // Subtle focal wash when highlighted
                    if (highlightAccent != null && w > 0f && h > 0f) {
                        drawOutline(
                            outline = outline,
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    highlightAccent.copy(alpha = 0.13f),
                                    Color.Transparent
                                ),
                                center = Offset(w * 0.90f, h * 0.14f),
                                radius = maxOf(w, h) * 0.62f
                            )
                        )
                    }

                    // Interactive press highlight
                    if (pressBloom > 0.01f) {
                        drawOutline(
                            outline = outline,
                            color = activePalette.primary.copy(alpha = 0.075f * pressBloom)
                        )
                    }

                    drawContent()

                    // Surgical Nothing Red hardware micro-LED reserved for elevated/highlighted modules
                    if (showOrnaments && (elevated || highlightAccent != null) && w >= 148.dp.toPx() && h >= 72.dp.toPx()) {
                        val ledColor = highlightAccent ?: activePalette.primary
                        val ledPad = 14.dp.toPx()
                        val ledCenter = Offset(w - ledPad, ledPad)
                        drawCircle(
                            color = ledColor.copy(alpha = 0.22f),
                            radius = 4.2.dp.toPx(),
                            center = ledCenter
                        )
                        drawCircle(
                            color = ledColor.copy(alpha = 0.95f),
                            radius = 1.65.dp.toPx(),
                            center = ledCenter
                        )
                    }

                    // Razor-clean industrial matte hairline border
                    drawOutline(
                        outline = outline,
                        color = when {
                            highlightAccent != null -> highlightAccent.copy(alpha = 0.46f)
                            elevated -> activePalette.borderHighlight.copy(alpha = 0.78f)
                            else -> activePalette.border.copy(alpha = 0.88f)
                        },
                        style = Stroke(width = 0.85.dp.toPx())
                    )
                }
        }

        else -> {
            // Solar Amber: Machined warm-carbon instrument panel with refined corner registration ticks
            val fill = when {
                highlightAccent != null -> Color(0xFF231A09)
                elevated -> activePalette.surfaceElevated
                else -> activePalette.surface
            }

            this
                .clip(shape)
                .background(fill, shape)
                .drawWithContent {
                    val w = size.width
                    val h = size.height
                    val outline = shape.createOutline(size, layoutDirection, this)
                    val accent = highlightAccent ?: activePalette.primary

                    // Subtle warm metallic top sheen inside panel
                    val topGlowH = (h * 0.24f).coerceAtLeast(1f)
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                accent.copy(alpha = if (elevated || highlightAccent != null) 0.07f else 0.032f),
                                Color.Transparent
                            ),
                            startY = 0f,
                            endY = topGlowH
                        ),
                        size = Size(w, topGlowH)
                    )

                    if (pressBloom > 0.01f) {
                        drawOutline(
                            outline = outline,
                            color = accent.copy(alpha = 0.085f * pressBloom)
                        )
                    }

                    drawContent()

                    // Recessed warm carbon hairline outline
                    drawOutline(
                        outline = outline,
                        brush = Brush.verticalGradient(
                            0.0f to accent.copy(alpha = if (elevated || highlightAccent != null) 0.34f else 0.18f),
                            0.25f to activePalette.borderHighlight.copy(alpha = 0.52f),
                            1.0f to activePalette.border.copy(alpha = 0.76f)
                        ),
                        style = Stroke(width = 0.85.dp.toPx())
                    )

                    // Ultra-delicate corner registration brackets (┌ ┐ └ ┘) on full cards only
                    if (showOrnaments && w >= 148.dp.toPx() && h >= 76.dp.toPx()) {
                        val inset = 6.dp.toPx()
                        val arm = if (h >= 116.dp.toPx()) 6.dp.toPx() else 4.5.dp.toPx()
                        val bracketStroke = 0.85.dp.toPx()
                        val bracketColor = accent.copy(
                            alpha = if (elevated || highlightAccent != null) 0.36f else 0.20f
                        )

                        // Top-left ┌
                        drawLine(bracketColor, Offset(inset, inset), Offset(inset + arm, inset), bracketStroke, StrokeCap.Square)
                        drawLine(bracketColor, Offset(inset, inset), Offset(inset, inset + arm), bracketStroke, StrokeCap.Square)
                        // Top-right ┐
                        drawLine(bracketColor, Offset(w - inset - arm, inset), Offset(w - inset, inset), bracketStroke, StrokeCap.Square)
                        drawLine(bracketColor, Offset(w - inset, inset), Offset(w - inset, inset + arm), bracketStroke, StrokeCap.Square)
                        // Bottom-left └
                        drawLine(bracketColor, Offset(inset, h - inset - arm), Offset(inset, h - inset), bracketStroke, StrokeCap.Square)
                        drawLine(bracketColor, Offset(inset, h - inset), Offset(inset + arm, h - inset), bracketStroke, StrokeCap.Square)
                        // Bottom-right ┘
                        drawLine(bracketColor, Offset(w - inset, h - inset - arm), Offset(w - inset, h - inset), bracketStroke, StrokeCap.Square)
                        drawLine(bracketColor, Offset(w - inset - arm, h - inset), Offset(w - inset, h - inset), bracketStroke, StrokeCap.Square)
                    }
                }
        }
    }
}

/**
 * Static highlight factor helper retained for API compatibility.
 */
@Composable
fun rememberLiquidGlassPulse(@Suppress("UNUSED_PARAMETER") enabled: Boolean): Float = 0f
