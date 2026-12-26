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
            // Optical Obsidian Liquid Glass (inspired by dark studio-lit curved glass lenses):
            // Deep crystal-black translucent body with near-zero milky frost, razor-sharp
            // diagonal specular rim highlights, and a soft inner caustic refraction bevel.
            val obsidianBase = if (elevated) Color(0xBD0B0E14) else Color(0x9407090D)
            val rimTopPeak = (if (elevated) 0.78f else 0.62f) + pressBloom * 0.14f
            val rimBotPeak = (if (elevated) 0.46f else 0.34f) + pressBloom * 0.10f
            val accentTint = highlightAccent ?: Color.White

            this
                .clip(shape)
                .background(obsidianBase, shape)
                .drawWithContent {
                    val w = size.width
                    val h = size.height
                    val outline = shape.createOutline(size, layoutDirection, this)
                    val diagEnd = Offset(w.coerceAtLeast(1f), h.coerceAtLeast(1f))

                    // 1. Subtle crystal-clear obsidian depth gradient (no chalky wash)
                    drawOutline(
                        outline = outline,
                        brush = Brush.verticalGradient(
                            0.00f to accentTint.copy(alpha = (if (elevated) 0.085f else 0.055f) + pressBloom * 0.045f),
                            0.18f to Color(0xFF0A0D13).copy(alpha = 0.06f),
                            0.82f to Color(0xFF000000).copy(alpha = 0.18f),
                            1.00f to accentTint.copy(alpha = (if (elevated) 0.050f else 0.032f) + pressBloom * 0.025f)
                        )
                    )

                    // 2. Crisp razor-thin upper meniscus reflection ribbon (tight 14% top edge)
                    val sheenH = (h * 0.14f).coerceAtLeast(1f).coerceAtMost(28.dp.toPx())
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = (if (elevated) 0.115f else 0.078f) + pressBloom * 0.05f),
                                Color.White.copy(alpha = 0.018f),
                                Color.Transparent
                            ),
                            startY = 0f,
                            endY = sheenH
                        ),
                        size = Size(w, sheenH)
                    )

                    // 3. Restrained chromatic edge aura when highlighted (mirrors colored icon bounce)
                    if (highlightAccent != null && w > 0f && h > 0f) {
                        drawOutline(
                            outline = outline,
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    highlightAccent.copy(alpha = 0.16f),
                                    highlightAccent.copy(alpha = 0.04f),
                                    Color.Transparent
                                ),
                                center = Offset(w * 0.16f, h * 0.12f),
                                radius = maxOf(w, h) * 0.72f
                            )
                        )
                        drawOutline(
                            outline = outline,
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    highlightAccent.copy(alpha = 0.09f),
                                    Color.Transparent
                                ),
                                center = Offset(w * 0.86f, h * 0.90f),
                                radius = maxOf(w, h) * 0.55f
                            )
                        )
                    }

                    // 4. Interactive press optical bloom
                    if (pressBloom > 0.01f) {
                        drawOutline(
                            outline = outline,
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.10f * pressBloom),
                                    Color.Transparent
                                ),
                                center = Offset(w * 0.5f, h * 0.30f),
                                radius = (maxOf(w, h) * 0.65f).coerceAtLeast(1f)
                            )
                        )
                    }

                    drawContent()

                    // 5. Soft inner optical caustic bevel (outer half clipped by clip(shape))
                    drawOutline(
                        outline = outline,
                        brush = Brush.linearGradient(
                            0.00f to accentTint.copy(alpha = if (elevated) 0.15f else 0.10f),
                            0.24f to Color.White.copy(alpha = 0.03f),
                            0.55f to Color.Transparent,
                            0.78f to Color.White.copy(alpha = 0.025f),
                            1.00f to accentTint.copy(alpha = if (elevated) 0.11f else 0.075f),
                            start = Offset.Zero,
                            end = diagEnd
                        ),
                        style = Stroke(width = 3.2.dp.toPx())
                    )

                    // 6. Razor-sharp curved studio specular rim (bright top-left & bottom-right, quiet sides)
                    drawOutline(
                        outline = outline,
                        brush = Brush.linearGradient(
                            0.00f to accentTint.copy(alpha = rimTopPeak),
                            0.20f to Color.White.copy(alpha = 0.24f),
                            0.46f to Color.White.copy(alpha = 0.07f),
                            0.64f to Color.White.copy(alpha = 0.07f),
                            0.84f to accentTint.copy(alpha = 0.20f),
                            1.00f to accentTint.copy(alpha = rimBotPeak),
                            start = Offset.Zero,
                            end = diagEnd
                        ),
                        style = Stroke(width = 0.95.dp.toPx())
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
 * Solid frosted modal surface modifier for dialogs, bottom sheets, dropdowns, and floating menus.
 * Uses [FocusThemePalette.modalSurface] / [FocusThemePalette.modalSurfaceElevated] (96%+ opaque
 * in Liquid Glass) with a subtle top pearl highlight and crisp theme border so underlying text
 * and widgets never bleed through.
 */
fun Modifier.focusFrostedModalPanel(
    shape: Shape,
    palette: FocusThemePalette? = null,
    elevated: Boolean = false,
    highlightAccent: Color? = null,
    showOrnaments: Boolean = false
): Modifier = composed {
    val activePalette = palette ?: LocalFocusTheme.current
    val baseFill = if (elevated) activePalette.modalSurfaceElevated else activePalette.modalSurface

    when {
        activePalette.isLiquidGlass -> {
            val accentTint = highlightAccent ?: Color.White
            this
                .clip(shape)
                .background(baseFill, shape)
                .drawWithContent {
                    val w = size.width
                    val h = size.height
                    val outline = shape.createOutline(size, layoutDirection, this)
                    val diagEnd = Offset(w.coerceAtLeast(1f), h.coerceAtLeast(1f))

                    // Tight razor meniscus highlight at top edge (less frost, high optical clarity)
                    val sheenH = (h * 0.14f).coerceAtLeast(1f).coerceAtMost(32.dp.toPx())
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                accentTint.copy(alpha = if (elevated) 0.11f else 0.08f),
                                Color.White.copy(alpha = 0.015f),
                                Color.Transparent
                            ),
                            startY = 0f,
                            endY = sheenH
                        ),
                        size = Size(w, sheenH)
                    )

                    if (highlightAccent != null && w > 0f && h > 0f) {
                        drawOutline(
                            outline = outline,
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    highlightAccent.copy(alpha = 0.15f),
                                    Color.Transparent
                                ),
                                center = Offset(w * 0.16f, h * 0.12f),
                                radius = maxOf(w, h) * 0.72f
                            )
                        )
                    }

                    drawContent()

                    // Soft inner caustic bevel for true blown-glass thickness
                    drawOutline(
                        outline = outline,
                        brush = Brush.linearGradient(
                            0.00f to accentTint.copy(alpha = if (elevated) 0.15f else 0.12f),
                            0.24f to Color.White.copy(alpha = 0.03f),
                            0.55f to Color.Transparent,
                            0.78f to Color.White.copy(alpha = 0.025f),
                            1.00f to accentTint.copy(alpha = if (elevated) 0.11f else 0.085f),
                            start = Offset.Zero,
                            end = diagEnd
                        ),
                        style = Stroke(width = 3.2.dp.toPx())
                    )

                    // Crisp diagonal obsidian glass specular rim
                    drawOutline(
                        outline = outline,
                        brush = Brush.linearGradient(
                            0.00f to accentTint.copy(alpha = 0.72f),
                            0.20f to Color.White.copy(alpha = 0.24f),
                            0.46f to Color.White.copy(alpha = 0.08f),
                            0.64f to Color.White.copy(alpha = 0.08f),
                            0.84f to accentTint.copy(alpha = 0.20f),
                            1.00f to accentTint.copy(alpha = 0.44f),
                            start = Offset.Zero,
                            end = diagEnd
                        ),
                        style = Stroke(width = 1.dp.toPx())
                    )
                }
        }

        activePalette.isNothingDot -> {
            this
                .clip(shape)
                .background(baseFill, shape)
                .drawWithContent {
                    val w = size.width
                    val h = size.height
                    val outline = shape.createOutline(size, layoutDirection, this)

                    val topWashH = (h * 0.22f).coerceAtLeast(1f)
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = if (elevated) 0.048f else 0.030f),
                                Color.Transparent
                            ),
                            startY = 0f,
                            endY = topWashH
                        ),
                        size = Size(w, topWashH)
                    )

                    drawContent()

                    if (showOrnaments && w >= 148.dp.toPx() && h >= 72.dp.toPx()) {
                        val ledColor = highlightAccent ?: activePalette.primary
                        val ledCenter = Offset(w - 14.dp.toPx(), 14.dp.toPx())
                        drawCircle(color = ledColor.copy(alpha = 0.26f), radius = 4.4.dp.toPx(), center = ledCenter)
                        drawCircle(color = ledColor, radius = 1.65.dp.toPx(), center = ledCenter)
                    }

                    drawOutline(
                        outline = outline,
                        brush = Brush.verticalGradient(
                            0.0f to (highlightAccent ?: Color.White).copy(alpha = 0.18f),
                            0.40f to activePalette.borderHighlight.copy(alpha = 0.85f),
                            1.0f to activePalette.border.copy(alpha = 0.90f)
                        ),
                        style = Stroke(width = 0.9.dp.toPx())
                    )
                }
        }

        else -> {
            val accent = highlightAccent ?: activePalette.primary
            this
                .clip(shape)
                .background(baseFill, shape)
                .drawWithContent {
                    val w = size.width
                    val h = size.height
                    val outline = shape.createOutline(size, layoutDirection, this)

                    val topGlowH = (h * 0.22f).coerceAtLeast(1f)
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                accent.copy(alpha = if (elevated) 0.075f else 0.045f),
                                Color.Transparent
                            ),
                            startY = 0f,
                            endY = topGlowH
                        ),
                        size = Size(w, topGlowH)
                    )

                    drawContent()

                    drawOutline(
                        outline = outline,
                        brush = Brush.verticalGradient(
                            0.0f to accent.copy(alpha = 0.36f),
                            0.30f to activePalette.borderHighlight.copy(alpha = 0.65f),
                            1.0f to activePalette.border.copy(alpha = 0.85f)
                        ),
                        style = Stroke(width = 0.9.dp.toPx())
                    )
                }
        }
    }
}

/**
 * Subtle curved diagonal specular rim for Material 3 `AlertDialog`, `ModalBottomSheet`, and
 * `DatePickerDialog` containers in **Liquid Glass** theme (no-op in Dot and Solar Amber).
 * Gives solid obsidian modals the same crisp optical blown-glass edge as [focusGlassPanel].
 */
fun Modifier.obsidianGlassRim(
    shape: Shape,
    palette: FocusThemePalette? = null,
    elevated: Boolean = false
): Modifier = composed {
    val activePalette = palette ?: LocalFocusTheme.current
    if (!activePalette.isLiquidGlass) {
        this
    } else {
        this.drawWithContent {
            val w = size.width
            val h = size.height
            val outline = shape.createOutline(size, layoutDirection, this)
            val diagEnd = Offset(w.coerceAtLeast(1f), h.coerceAtLeast(1f))

            drawContent()

            // Inner soft caustic bevel (outer half clipped on RoundedCornerShape dialogs/sheets)
            drawOutline(
                outline = outline,
                brush = Brush.linearGradient(
                    0.00f to Color.White.copy(alpha = if (elevated) 0.14f else 0.10f),
                    0.22f to Color.White.copy(alpha = 0.025f),
                    0.55f to Color.Transparent,
                    0.80f to Color.White.copy(alpha = 0.025f),
                    1.00f to Color.White.copy(alpha = if (elevated) 0.10f else 0.075f),
                    start = Offset.Zero,
                    end = diagEnd
                ),
                style = Stroke(width = 3.dp.toPx())
            )

            // Crisp razor diagonal specular edge
            drawOutline(
                outline = outline,
                brush = Brush.linearGradient(
                    0.00f to Color.White.copy(alpha = if (elevated) 0.78f else 0.66f),
                    0.18f to Color.White.copy(alpha = 0.22f),
                    0.46f to Color.White.copy(alpha = 0.07f),
                    0.66f to Color.White.copy(alpha = 0.07f),
                    0.84f to Color.White.copy(alpha = 0.18f),
                    1.00f to Color.White.copy(alpha = if (elevated) 0.48f else 0.38f),
                    start = Offset.Zero,
                    end = diagEnd
                ),
                style = Stroke(width = 1.dp.toPx())
            )
        }
    }
}

/**
 * Static highlight factor helper retained for API compatibility.
 */
@Composable
fun rememberLiquidGlassPulse(@Suppress("UNUSED_PARAMETER") enabled: Boolean): Float = 0f
