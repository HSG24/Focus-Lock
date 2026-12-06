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
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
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
 * Tactile theme-crafted adaptive built-in keypad for the 10-question unlock challenge:
 * - **Dot**: Matte OLED graphite hardware deck with micro-dot grid, crisp square-ish keycaps & crimson LED accents
 * - **Glass**: Frosted cyan-indigo translucent glass dock with specular top bevels
 * - **Solar Amber**: Warm Braun / Teenage Engineering sculpted hardware deck with 3D tactile key lips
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
    val dockShape = remember { RoundedCornerShape(24.dp) }
    val dockFill = when {
        palette.isLiquidGlass -> Color(0x880B1222)
        palette.isNothingDot -> Color(0xFF0A0A0E)
        else -> Color(0xFF110C07)
    }
    val dockBorderBrush = when {
        palette.isLiquidGlass -> Brush.verticalGradient(
            listOf(Color(0xFF38BDF8).copy(alpha = 0.40f), Color(0xFF818CF8).copy(alpha = 0.16f))
        )
        palette.isNothingDot -> Brush.verticalGradient(
            listOf(Color.White.copy(alpha = 0.16f), palette.border.copy(alpha = 0.72f))
        )
        else -> Brush.verticalGradient(
            listOf(palette.primary.copy(alpha = 0.34f), palette.border.copy(alpha = 0.78f))
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(dockShape)
            .background(dockFill, dockShape)
            .drawBehind {
                if (palette.isNothingDot) {
                    val pitch = 14.dp.toPx()
                    val dotR = 0.75.dp.toPx()
                    var x = pitch * 0.7f
                    while (x < size.width - pitch * 0.4f) {
                        var y = pitch * 0.7f
                        while (y < size.height - pitch * 0.4f) {
                            drawCircle(
                                color = Color.White.copy(alpha = 0.045f),
                                radius = dotR,
                                center = Offset(x, y)
                            )
                            y += pitch
                        }
                        x += pitch
                    }
                }
            }
            .border(0.9.dp, dockBorderBrush, dockShape)
            .padding(horizontal = 10.dp, vertical = 10.dp)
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

        // Primary Submit / Verify pill button styled natively per theme
        val submitInteraction = remember { MutableInteractionSource() }
        val submitScale = rememberSpringPressScale(submitInteraction)
        val submitShape = RoundedCornerShape(if (palette.isNothingDot) 16.dp else 28.dp)
        val disabledBg = when {
            palette.isLiquidGlass -> Color(0xFF141E33)
            palette.isNothingDot -> Color(0xFF16161C)
            else -> Color(0xFF21180F)
        }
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
                disabledContainerColor = disabledBg,
                disabledContentColor = palette.textSecondary.copy(alpha = 0.65f)
            ),
            elevation = ButtonDefaults.buttonElevation(
                defaultElevation = 0.dp,
                pressedElevation = 0.dp
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .graphicsLayer {
                    scaleX = submitScale
                    scaleY = submitScale
                }
                .border(
                    width = 0.9.dp,
                    color = if (canSubmit) palette.primary else palette.border.copy(alpha = 0.72f),
                    shape = submitShape
                )
                .testTag("quiz_submit_button")
        ) {
            Text(
                text = "Submit Answer",
                fontFamily = if (palette.isNothingDot || palette.isSolarAmber) palette.displayFont else palette.bodyFont,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.35.sp
            )
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                modifier = Modifier.size(17.dp)
            )
        }
    }
}

@Composable
private fun NumericQuizPad(
    palette: FocusThemePalette,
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
    val radius = when {
        palette.isNothingDot -> 12.dp
        palette.isLiquidGlass -> 18.dp
        else -> 14.dp
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("quiz_numeric_pad"),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        rows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                row.forEach { digit ->
                    KeypadTile(
                        label = digit,
                        palette = palette,
                        height = 50.dp,
                        cornerRadius = radius,
                        fontSizeSp = 20f,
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
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            KeypadActionTile(
                icon = Icons.Outlined.RestartAlt,
                contentDescription = "Clear answer",
                label = "CLR",
                palette = palette,
                height = 50.dp,
                cornerRadius = radius,
                onClick = onClear,
                modifier = Modifier
                    .weight(1f)
                    .testTag("quiz_key_clear")
            )
            KeypadTile(
                label = "0",
                palette = palette,
                height = 50.dp,
                cornerRadius = radius,
                fontSizeSp = 20f,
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
                height = 50.dp,
                cornerRadius = radius,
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
    onLetter: (String) -> Unit,
    onClear: () -> Unit,
    onBackspace: () -> Unit
) {
    val row1 = remember { listOf("Q", "W", "E", "R", "T", "Y", "U", "I", "O", "P") }
    val row2 = remember { listOf("A", "S", "D", "F", "G", "H", "J", "K", "L") }
    val row3 = remember { listOf("Z", "X", "C", "V", "B", "N", "M") }
    val alphaKeyHeight = 50.dp
    val alphaCornerRadius = when {
        palette.isNothingDot -> 9.dp
        palette.isLiquidGlass -> 13.dp
        else -> 11.dp
    }
    val alphaFontSizeSp = 16.5f

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("quiz_alpha_pad"),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        // Row 1: 10 symmetrical keys
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.5.dp)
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

        // Row 2: 9 keys centered with symmetrical half-key inset
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(4.5.dp)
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

        // Row 3: Left-right symmetric Reset (↺) + 7 letter keys + Backspace (⌫)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.5.dp)
        ) {
            KeypadActionTile(
                icon = Icons.Outlined.RestartAlt,
                contentDescription = "Clear answer",
                label = null,
                palette = palette,
                height = alphaKeyHeight,
                cornerRadius = alphaCornerRadius,
                onClick = onClear,
                modifier = Modifier
                    .weight(1.42f)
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
                    .weight(1.42f)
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
    val pressed by interactionSource.collectIsPressedAsState()
    val scale = rememberSpringPressScale(interactionSource, pressedScale = 0.91f)
    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    val fill = when {
        palette.isLiquidGlass -> if (pressed) Color(0xCC1E3052) else Color(0xA6142038)
        palette.isNothingDot -> if (pressed) Color(0xFF281216) else Color(0xFF17171E)
        else -> if (pressed) Color(0xFF332314) else Color(0xFF231A10)
    }

    Box(
        modifier = modifier
            .height(height)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                if (palette.isSolarAmber && pressed) {
                    translationY = 1.5.dp.toPx()
                }
            }
            .clip(shape)
            .background(fill, shape)
            .drawWithCache {
                val cornerPx = cornerRadius.toPx()
                val cr = CornerRadius(cornerPx, cornerPx)
                val strokeW = 0.9.dp.toPx()
                onDrawWithContent {
                    drawContent()
                    when {
                        palette.isLiquidGlass -> {
                            drawRoundRect(
                                brush = Brush.verticalGradient(
                                    0.0f to (if (pressed) Color(0xFF38BDF8) else Color(0xFFE0F2FE)).copy(alpha = 0.42f),
                                    0.45f to Color(0xFF38BDF8).copy(alpha = 0.14f),
                                    1.0f to Color(0xFF818CF8).copy(alpha = 0.16f)
                                ),
                                cornerRadius = cr,
                                style = Stroke(width = strokeW)
                            )
                        }
                        palette.isNothingDot -> {
                            drawRoundRect(
                                brush = Brush.verticalGradient(
                                    0.0f to (if (pressed) palette.primary else Color.White).copy(alpha = if (pressed) 0.72f else 0.22f),
                                    0.6f to Color.White.copy(alpha = 0.08f),
                                    1.0f to Color.Black.copy(alpha = 0.40f)
                                ),
                                cornerRadius = cr,
                                style = Stroke(width = strokeW)
                            )
                            if (useNumeralFont) {
                                drawCircle(
                                    color = if (pressed) palette.primary else palette.textSecondary.copy(alpha = 0.35f),
                                    radius = 1.15.dp.toPx(),
                                    center = Offset(size.width - 7.dp.toPx(), 7.dp.toPx())
                                )
                            }
                        }
                        else -> {
                            // Tactile Braun / Teenage Engineering keycap rim + subtle bottom shadow lip
                            drawRoundRect(
                                brush = Brush.verticalGradient(
                                    0.0f to palette.primary.copy(alpha = if (pressed) 0.75f else 0.42f),
                                    0.65f to palette.borderHighlight.copy(alpha = 0.56f),
                                    1.0f to Color.Black.copy(alpha = 0.75f)
                                ),
                                cornerRadius = cr,
                                style = Stroke(width = strokeW)
                            )
                            if (!pressed) {
                                drawLine(
                                    color = Color.Black.copy(alpha = 0.42f),
                                    start = Offset(4.dp.toPx(), size.height - 1.5.dp.toPx()),
                                    end = Offset(size.width - 4.dp.toPx(), size.height - 1.5.dp.toPx()),
                                    strokeWidth = 2.dp.toPx()
                                )
                            }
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
            fontFamily = when {
                useNumeralFont -> palette.numeralFont
                palette.isNothingDot -> JetBrainsMono
                else -> palette.bodyFont
            },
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
    val pressed by interactionSource.collectIsPressedAsState()
    val scale = rememberSpringPressScale(interactionSource, pressedScale = 0.91f)
    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    val fill = when {
        palette.isLiquidGlass -> if (pressed) Color(0x991C2B48) else Color(0x880E1628)
        palette.isNothingDot -> if (pressed) Color(0xFF281216) else Color(0xFF13131A)
        else -> if (pressed) Color(0xFF2F2012) else Color(0xFF1A130C)
    }
    val stroke = when {
        palette.isLiquidGlass -> Color(0xFF38BDF8).copy(alpha = 0.34f)
        palette.isNothingDot -> palette.primary.copy(alpha = 0.34f)
        else -> palette.primary.copy(alpha = 0.36f)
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
            .border(width = 0.9.dp, color = stroke, shape = shape)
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
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                color = palette.primary
            )
        } else {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = palette.textPrimary.copy(alpha = 0.88f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
