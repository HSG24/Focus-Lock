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
            val smokeBase = if (elevated) Color(0x9E121722) else Color(0x880C1018)
            val topSpecAlpha = (if (elevated) 0.135f else 0.088f) + pressBloom * 0.06f
            val midTintAlpha = (if (elevated) 0.048f else 0.032f) + pressBloom * 0.025f
            val bottomCatchAlpha = (if (elevated) 0.068f else 0.044f) + pressBloom * 0.022f

            this
                .clip(shape)
                .background(smokeBase, shape)
                .drawWithContent {
                    val w = size.width
                    val h = size.height
                    val outline = shape.createOutline(size, layoutDirection, this)

                    // 1. Deep optical smoked-glass body gradient
                    drawOutline(
                        outline = outline,
                        brush = Brush.verticalGradient(
                            0.0f to (highlightAccent ?: Color(0xFFE3ECFC)).copy(alpha = topSpecAlpha),
                            0.26f to Color(0xFFA8BCE0).copy(alpha = midTintAlpha),
                            0.72f to Color(0xFF030508).copy(alpha = 0.20f),
                            1.0f to Color(0xFFB4C3DC).copy(alpha = bottomCatchAlpha)
                        )
                    )

                    // 2. Clean upper optical specular wash
                    val sheenH = (h * 0.28f).coerceAtLeast(1f)
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.085f + pressBloom * 0.05f),
                                Color.Transparent
                            ),
                            startY = 0f,
                            endY = sheenH
                        ),
                        size = Size(w, sheenH)
                    )

                    // 3. Highlight accent optical aura
                    if (highlightAccent != null && w > 0f && h > 0f) {
                        drawOutline(
                            outline = outline,
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    highlightAccent.copy(alpha = 0.14f),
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
                                    Color(0xFFDCE6F8).copy(alpha = 0.11f * pressBloom),
                                    Color.Transparent
                                ),
                                center = Offset(w * 0.5f, h * 0.38f),
                                radius = (maxOf(w, h) * 0.72f).coerceAtLeast(1f)
                            )
                        )
                    }

                    drawContent()

                    // 5. Crisp 360-degree pearl-white glass bevel rim
                    drawOutline(
                        outline = outline,
                        brush = Brush.verticalGradient(
                            0.0f to (highlightAccent ?: Color.White).copy(
                                alpha = (if (elevated) 0.38f else 0.26f) + pressBloom * 0.14f
                            ),
                            0.32f to Color.White.copy(alpha = 0.11f),
                            0.74f to Color.White.copy(alpha = 0.09f),
                            1.0f to Color.White.copy(alpha = 0.22f)
                        ),
                        style = Stroke(width = 0.9.dp.toPx())
                    )
                }
        }

        activePalette.isNothingDot -> {
            // Precision Nothing OS Hardware Minimal: anodized matte obsidian module with subtle
            // vertical machining sheen, crisp top-lit bevel rim, and surgical red telemetry LED
            // reserved for active/elevated hero cards.
            val fillTop = when {
                highlightAccent != null -> Color(0xFF1F0C0F)
                elevated -> Color(0xFF1C1C24)
                else -> Color(0xFF14141A)
            }
            val fillBottom = when {
                highlightAccent != null -> Color(0xFF120709)
                elevated -> Color(0xFF121218)
                else -> Color(0xFF0C0C10)
            }

            this
                .clip(shape)
                .background(fillBottom, shape)
                .drawWithContent {
                    val w = size.width
                    val h = size.height
                    val outline = shape.createOutline(size, layoutDirection, this)

                    // 1. Subtle anodized matte vertical gradient body
                    drawOutline(
                        outline = outline,
                        brush = Brush.verticalGradient(
                            0.0f to fillTop,
                            0.55f to fillBottom,
                            1.0f to fillBottom
                        )
                    )

                    // 2. Whisper-thin top matte hardware highlight catch
                    val topWashH = (h * 0.24f).coerceAtLeast(1f)
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = if (elevated) 0.052f else 0.032f),
                                Color.Transparent
                            ),
                            startY = 0f,
                            endY = topWashH
                        ),
                        size = Size(w, topWashH)
                    )

                    // 3. Subtle focal wash when highlighted
                    if (highlightAccent != null && w > 0f && h > 0f) {
                        drawOutline(
                            outline = outline,
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    highlightAccent.copy(alpha = 0.16f),
                                    Color.Transparent
                                ),
                                center = Offset(w * 0.90f, h * 0.14f),
                                radius = maxOf(w, h) * 0.62f
                            )
                        )
                    }

                    // 4. Interactive press highlight
                    if (pressBloom > 0.01f) {
                        drawOutline(
                            outline = outline,
                            color = activePalette.primary.copy(alpha = 0.085f * pressBloom)
                        )
                    }

                    drawContent()

                    // 5. Surgical Nothing Red hardware micro-LED reserved for elevated/highlighted modules
                    if (showOrnaments && (elevated || highlightAccent != null) && w >= 148.dp.toPx() && h >= 72.dp.toPx()) {
                        val ledColor = highlightAccent ?: activePalette.primary
                        val ledPad = 14.dp.toPx()
                        val ledCenter = Offset(w - ledPad, ledPad)
                        drawCircle(
                            color = ledColor.copy(alpha = 0.28f),
                            radius = 4.6.dp.toPx(),
                            center = ledCenter
                        )
                        drawCircle(
                            color = ledColor.copy(alpha = 0.96f),
                            radius = 1.7.dp.toPx(),
                            center = ledCenter
                        )
                    }

                    // 6. Crisp top-lit anodized bevel hairline border (subtle warm bounce along bottom edge)
                    drawOutline(
                        outline = outline,
                        brush = Brush.verticalGradient(
                            0.0f to (highlightAccent ?: Color.White).copy(
                                alpha = when {
                                    highlightAccent != null -> 0.56f
                                    elevated -> 0.22f
                                    else -> 0.15f
                                }
                            ),
                            0.35f to when {
                                highlightAccent != null -> highlightAccent.copy(alpha = 0.34f)
                                elevated -> activePalette.borderHighlight.copy(alpha = 0.85f)
                                else -> activePalette.border.copy(alpha = 0.95f)
                            },
                            1.0f to when {
                                highlightAccent != null -> highlightAccent.copy(alpha = 0.22f)
                                else -> activePalette.border.copy(alpha = 0.85f)
                            }
                        ),
                        style = Stroke(width = 0.9.dp.toPx())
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
