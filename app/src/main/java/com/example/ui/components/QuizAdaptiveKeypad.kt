package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.QuizInputMode
import com.example.ui.theme.FocusThemePalette
import com.example.ui.theme.JetBrainsMono

/**
 * Tactile adaptive built-in keypad for the 10-question unlock challenge.
 *
 * Automatically adapts between a precision 3x4 numeric pad (for math/reflex
 * challenges) and a minimalist QWERTY A-Z keypad (for word/letter challenges)
 * directly inside the overlay so the system keyboard never disrupts the UI.
 */
@Composable
internal fun QuizAdaptiveKeypad(
    inputMode: QuizInputMode,
    canSubmit: Boolean,
    hapticEnabled: Boolean,
    palette: FocusThemePalette,
    onChar: (String) -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = rememberFocusHaptics()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("quiz_adaptive_keypad"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        AnimatedContent(
            targetState = inputMode,
            transitionSpec = {
                fadeIn(animationSpec = tween(180)) togetherWith fadeOut(animationSpec = tween(140))
            },
            label = "quiz_keypad_mode"
        ) { mode ->
            when (mode) {
                QuizInputMode.NUMERIC -> {
                    NumericQuizPad(
                        palette = palette,
                        hapticEnabled = hapticEnabled,
                        onDigit = { digit ->
                            if (hapticEnabled) haptics.tap()
                            onChar(digit)
                        },
                        onClear = {
                            if (hapticEnabled) haptics.tick()
                            onClear()
                        },
                        onBackspace = {
                            if (hapticEnabled) haptics.tick()
                            onBackspace()
                        }
                    )
                }

                QuizInputMode.ALPHA -> {
                    AlphaQuizPad(
                        palette = palette,
                        hapticEnabled = hapticEnabled,
                        onLetter = { letter ->
                            if (hapticEnabled) haptics.tap()
                            onChar(letter)
                        },
                        onClear = {
                            if (hapticEnabled) haptics.tick()
                            onClear()
                        },
                        onBackspace = {
                            if (hapticEnabled) haptics.tick()
                            onBackspace()
                        }
                    )
                }
            }
        }

        // Primary Submit / Verify pill button with crisp border even while waiting for input
        val submitInteraction = remember { MutableInteractionSource() }
        val submitScale = rememberSpringPressScale(submitInteraction)
        val submitShape = RoundedCornerShape(50)
        Button(
            onClick = {
                if (canSubmit) {
                    if (hapticEnabled) haptics.confirm()
                    onSubmit()
                }
            },
            enabled = canSubmit,
            interactionSource = submitInteraction,
            shape = submitShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = palette.primary,
                contentColor = palette.onPrimary,
                disabledContainerColor = Color(0xFF1B1D26),
                disabledContentColor = palette.textPrimary.copy(alpha = 0.62f)
            ),
            elevation = ButtonDefaults.buttonElevation(
                defaultElevation = 0.dp,
                pressedElevation = 0.dp
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .graphicsLayer {
                    scaleX = submitScale
                    scaleY = submitScale
                }
                .border(
                    width = 1.dp,
                    color = if (canSubmit) palette.primary else Color.White.copy(alpha = 0.16f),
                    shape = submitShape
                )
                .testTag("quiz_submit_button")
        ) {
            Text(
                text = "Submit Answer",
                fontFamily = palette.bodyFont,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.25.sp
            )
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun NumericQuizPad(
    palette: FocusThemePalette,
    hapticEnabled: Boolean,
    onDigit: (String) -> Unit,
    onClear: () -> Unit,
    onBackspace: () -> Unit
) {
    val rows = remember {
        listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9")
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("quiz_numeric_pad"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        rows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                row.forEach { digit ->
                    KeypadTile(
                        label = digit,
                        palette = palette,
                        height = 52.dp,
                        cornerRadius = 18.dp,
                        fontSizeSp = 21f,
                        useNumeralFont = true,
                        onClick = { onDigit(digit) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quiz_key_$digit")
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            KeypadActionTile(
                icon = Icons.Outlined.Clear,
                contentDescription = "Clear answer",
                label = "CLR",
                palette = palette,
                height = 52.dp,
                cornerRadius = 18.dp,
                onClick = onClear,
                modifier = Modifier
                    .weight(1f)
                    .testTag("quiz_key_clear")
            )
            KeypadTile(
                label = "0",
                palette = palette,
                height = 52.dp,
                cornerRadius = 18.dp,
                fontSizeSp = 21f,
                useNumeralFont = true,
                onClick = { onDigit("0") },
                modifier = Modifier
                    .weight(1f)
                    .testTag("quiz_key_0")
            )
            KeypadActionTile(
                icon = Icons.AutoMirrored.Outlined.Backspace,
                contentDescription = "Backspace",
                label = null,
                palette = palette,
                height = 52.dp,
                cornerRadius = 18.dp,
                onClick = onBackspace,
                modifier = Modifier
                    .weight(1f)
                    .testTag("quiz_key_backspace")
            )
        }
    }
}

@Composable
private fun AlphaQuizPad(
    palette: FocusThemePalette,
    hapticEnabled: Boolean,
    onLetter: (String) -> Unit,
    onClear: () -> Unit,
    onBackspace: () -> Unit
) {
    val row1 = remember { listOf("Q", "W", "E", "R", "T", "Y", "U", "I", "O", "P") }
    val row2 = remember { listOf("A", "S", "D", "F", "G", "H", "J", "K", "L") }
    val row3 = remember { listOf("Z", "X", "C", "V", "B", "N", "M") }
    val alphaKeyHeight = 58.dp
    val alphaCornerRadius = 13.dp
    val alphaFontSizeSp = 17.5f

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("quiz_alpha_pad"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Row 1: 10 keys
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            row1.forEach { key ->
                KeypadTile(
                    label = key,
                    palette = palette,
                    height = alphaKeyHeight,
                    cornerRadius = alphaCornerRadius,
                    fontSizeSp = alphaFontSizeSp,
                    useNumeralFont = false,
                    onClick = { onLetter(key) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quiz_key_$key")
                )
            }
        }

        // Row 2: 9 keys centered with subtle half-key margins
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            row2.forEach { key ->
                KeypadTile(
                    label = key,
                    palette = palette,
                    height = alphaKeyHeight,
                    cornerRadius = alphaCornerRadius,
                    fontSizeSp = alphaFontSizeSp,
                    useNumeralFont = false,
                    onClick = { onLetter(key) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quiz_key_$key")
                )
            }
        }

        // Row 3: Clear + 7 keys + Backspace
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            KeypadActionTile(
                icon = Icons.Outlined.Clear,
                contentDescription = "Clear answer",
                label = "CLR",
                palette = palette,
                height = alphaKeyHeight,
                cornerRadius = alphaCornerRadius,
                onClick = onClear,
                modifier = Modifier
                    .weight(1.4f)
                    .testTag("quiz_key_clear")
            )
            row3.forEach { key ->
                KeypadTile(
                    label = key,
                    palette = palette,
                    height = alphaKeyHeight,
                    cornerRadius = alphaCornerRadius,
                    fontSizeSp = alphaFontSizeSp,
                    useNumeralFont = false,
                    onClick = { onLetter(key) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quiz_key_$key")
                )
            }
            KeypadActionTile(
                icon = Icons.AutoMirrored.Outlined.Backspace,
                contentDescription = "Backspace",
                label = null,
                palette = palette,
                height = alphaKeyHeight,
                cornerRadius = alphaCornerRadius,
                onClick = onBackspace,
                modifier = Modifier
                    .weight(1.4f)
                    .testTag("quiz_key_backspace")
            )
        }
    }
}

@Composable
private fun KeypadTile(
    label: String,
    palette: FocusThemePalette,
    height: Dp,
    cornerRadius: Dp,
    fontSizeSp: Float,
    useNumeralFont: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val scale = rememberSpringPressScale(interactionSource, pressedScale = 0.92f)
    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    val fill = when {
        palette.isLiquidGlass -> Color(0xCC07090D)
        palette.isNothingDot -> Color(0xFF1D1E26)
        else -> Color(0xFF262016)
    }

    Box(
        modifier = modifier
            .height(height)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(fill, shape)
            .drawWithCache {
                val cornerPx = cornerRadius.toPx()
                val cr = CornerRadius(cornerPx, cornerPx)
                val strokeW = 0.95.dp.toPx()
                val innerW = 2.6.dp.toPx()
                onDrawWithContent {
                    if (palette.isLiquidGlass) {
                        val sheenH = (size.height * 0.24f).coerceAtLeast(1f)
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(Color.White.copy(alpha = 0.08f), Color.Transparent),
                                startY = 0f,
                                endY = sheenH
                            ),
                            size = Size(size.width, sheenH)
                        )
                    }
                    drawContent()
                    when {
                        palette.isLiquidGlass -> {
                            val diagEnd = Offset(size.width.coerceAtLeast(1f), size.height.coerceAtLeast(1f))
                            drawRoundRect(
                                brush = Brush.linearGradient(
                                    0.00f to Color.White.copy(alpha = 0.14f),
                                    0.32f to Color.White.copy(alpha = 0.02f),
                                    0.68f to Color.Transparent,
                                    1.00f to Color.White.copy(alpha = 0.09f),
                                    start = Offset.Zero,
                                    end = diagEnd
                                ),
                                cornerRadius = cr,
                                style = Stroke(width = innerW)
                            )
                            drawRoundRect(
                                brush = Brush.linearGradient(
                                    0.00f to Color.White.copy(alpha = 0.72f),
                                    0.22f to Color.White.copy(alpha = 0.22f),
                                    0.50f to Color.White.copy(alpha = 0.07f),
                                    0.80f to Color.White.copy(alpha = 0.18f),
                                    1.00f to Color.White.copy(alpha = 0.42f),
                                    start = Offset.Zero,
                                    end = diagEnd
                                ),
                                cornerRadius = cr,
                                style = Stroke(width = strokeW)
                            )
                        }
                        palette.isNothingDot -> {
                            drawRoundRect(
                                brush = Brush.verticalGradient(
                                    0.0f to Color.White.copy(alpha = 0.24f),
                                    0.55f to Color.White.copy(alpha = 0.09f),
                                    1.0f to Color.White.copy(alpha = 0.06f)
                                ),
                                cornerRadius = cr,
                                style = Stroke(width = strokeW)
                            )
                            if (useNumeralFont) {
                                drawCircle(
                                    color = palette.textPrimary.copy(alpha = 0.22f),
                                    radius = 1.dp.toPx(),
                                    center = Offset(size.width - 7.dp.toPx(), 7.dp.toPx())
                                )
                            }
                        }
                        else -> {
                            drawRoundRect(
                                brush = Brush.verticalGradient(
                                    0.0f to palette.primary.copy(alpha = 0.38f),
                                    0.45f to palette.borderHighlight.copy(alpha = 0.56f),
                                    1.0f to palette.border.copy(alpha = 0.78f)
                                ),
                                cornerRadius = cr,
                                style = Stroke(width = strokeW)
                            )
                        }
                    }
                }
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontFamily = if (useNumeralFont) palette.numeralFont else palette.bodyFont,
            fontSize = fontSizeSp.sp,
            fontWeight = FontWeight.SemiBold,
            color = palette.textPrimary,
            maxLines = 1
        )
    }
}

@Composable
private fun KeypadActionTile(
    icon: ImageVector,
    contentDescription: String,
    label: String?,
    palette: FocusThemePalette,
    height: Dp,
    cornerRadius: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val scale = rememberSpringPressScale(interactionSource, pressedScale = 0.92f)
    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    val fill = if (palette.isLiquidGlass) {
        Color(0xA8090B10)
    } else {
        Color(0xFF15161E)
    }
    val stroke = Color.White.copy(alpha = if (palette.isLiquidGlass) 0.42f else 0.16f)

    Box(
        modifier = modifier
            .height(height)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .then(
                if (palette.isLiquidGlass) {
                    Modifier.focusGlassPanel(shape = shape, palette = palette, elevated = false, showOrnaments = false)
                } else {
                    Modifier
                        .clip(shape)
                        .background(fill, shape)
                        .border(width = 0.9.dp, color = stroke, shape = shape)
                }
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        if (label != null) {
            Text(
                text = label,
                fontFamily = JetBrainsMono,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.sp,
                color = palette.textPrimary.copy(alpha = 0.85f)
            )
        } else {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = palette.textPrimary.copy(alpha = 0.85f),
                modifier = Modifier.size(19.dp)
            )
        }
    }
}
